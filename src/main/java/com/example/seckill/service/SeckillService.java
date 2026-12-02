package com.example.seckill.service;

import com.example.seckill.common.BusinessException;
import com.example.seckill.common.ResultCode;
import com.example.seckill.entity.SeckillOrder;
import com.example.seckill.entity.SeckillProduct;
import com.example.seckill.mapper.SeckillOrderMapper;
import com.example.seckill.mapper.SeckillProductMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * 秒杀核心服务
 * <p>
 * 链路：Redis 判断+扣减（Lua 原子） → 数据库扣减兜底 → 落订单
 */
@Slf4j
@Service
public class SeckillService {

    /** 库存 key 前缀 */
    private static final String STOCK_KEY = "seckill:stock:";

    /** 已购用户集合 key 前缀 */
    private static final String USERS_KEY = "seckill:users:";

    /** Lua 脚本：整体原子执行，避免"查-判断-扣"三步被并发穿插 */
    private static final DefaultRedisScript<Long> SECKILL_SCRIPT;

    static {
        SECKILL_SCRIPT = new DefaultRedisScript<>();
        SECKILL_SCRIPT.setLocation(new ClassPathResource("lua/seckill.lua"));
        SECKILL_SCRIPT.setResultType(Long.class);
    }

    private final StringRedisTemplate redisTemplate;
    private final SeckillProductMapper seckillProductMapper;
    private final SeckillOrderMapper seckillOrderMapper;

    public SeckillService(StringRedisTemplate redisTemplate,
                          SeckillProductMapper seckillProductMapper,
                          SeckillOrderMapper seckillOrderMapper) {
        this.redisTemplate = redisTemplate;
        this.seckillProductMapper = seckillProductMapper;
        this.seckillOrderMapper = seckillOrderMapper;
    }

    // ------------------------------------------------------------------
    // 预热：活动开始前把库存加载进 Redis
    // ------------------------------------------------------------------

    public int preload(Long seckillId) {
        SeckillProduct sp = seckillProductMapper.selectById(seckillId);
        if (sp == null) {
            throw new BusinessException(ResultCode.PRODUCT_NOT_FOUND, "秒杀活动不存在");
        }

        redisTemplate.opsForValue().set(STOCK_KEY + seckillId, String.valueOf(sp.getStock()));
        // 清空已购用户，避免上一轮活动的数据残留
        redisTemplate.delete(USERS_KEY + seckillId);

        log.info("库存预热完成 | seckillId={} stock={}", seckillId, sp.getStock());
        return sp.getStock();
    }

    // ------------------------------------------------------------------
    // 查询剩余库存（以 Redis 为准）
    // ------------------------------------------------------------------

    public int stock(Long seckillId) {
        String value = redisTemplate.opsForValue().get(STOCK_KEY + seckillId);
        if (value == null) {
            throw new BusinessException(ResultCode.SECKILL_NOT_START, "库存未预热，请先调用预热接口");
        }
        return Integer.parseInt(value);
    }

    // ------------------------------------------------------------------
    // 秒杀
    // ------------------------------------------------------------------

    /**
     * 注意：@Transactional 加在 public 方法上才生效。
     * 如果抽一个 private 方法加注解，属于"同类内部自调用"，Spring 代理不生效，事务会失效。
     */
    @Transactional(rollbackFor = Exception.class)
    public String seckill(Long seckillId, Long userId) {

        List<String> keys = List.of(STOCK_KEY + seckillId, USERS_KEY + seckillId);

        // 1. Redis 侧原子判断 + 扣减
        Long result = redisTemplate.execute(SECKILL_SCRIPT, keys, String.valueOf(userId));

        if (result == null) {
            throw new BusinessException(ResultCode.SYSTEM_ERROR);
        }
        if (result == -1L) {
            throw new BusinessException(ResultCode.SECKILL_NOT_START, "库存未预热，请先调用预热接口");
        }
        if (result == -2L) {
            throw new BusinessException(ResultCode.REPEAT_SECKILL);
        }
        if (result == 0L) {
            throw new BusinessException(ResultCode.STOCK_EMPTY);
        }

        // 2. 数据库落库；失败必须回滚 Redis，否则会"少卖"
        try {
            saveOrder(seckillId, userId);
        } catch (RuntimeException e) {
            redisTemplate.opsForValue().increment(STOCK_KEY + seckillId);
            redisTemplate.opsForSet().remove(USERS_KEY + seckillId, String.valueOf(userId));
            log.error("落库失败，已回滚 Redis 库存 | seckillId={} userId={}", seckillId, userId, e);
            throw e;
        }

        log.info("抢购成功 | seckillId={} userId={}", seckillId, userId);
        return "抢购成功";
    }

    /**
     * 数据库扣减 + 落订单
     * 这是 Redis 之后的第二道防线：
     * 即使 Redis 扣减出了偏差，SQL 里的 stock > 0 也保证库存不会变成负数。
     */
    private void saveOrder(Long seckillId, Long userId) {

        int rows = seckillProductMapper.deductStock(seckillId);
        if (rows == 0) {
            throw new BusinessException(ResultCode.STOCK_EMPTY, "数据库库存不足");
        }

        SeckillOrder order = new SeckillOrder();
        order.setOrderNo(UUID.randomUUID().toString().replace("-", ""));
        order.setUserId(userId);
        order.setSeckillId(seckillId);
        order.setStatus(0);

        try {
            seckillOrderMapper.insert(order);
        } catch (DuplicateKeyException e) {
            // 唯一索引 uk_user_seckill 拦住了重复下单
            throw new BusinessException(ResultCode.REPEAT_SECKILL, "请勿重复下单");
        }
    }
}
