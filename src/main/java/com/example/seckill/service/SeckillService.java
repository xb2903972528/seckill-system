package com.example.seckill.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.seckill.common.BusinessException;
import com.example.seckill.common.ResultCode;
import com.example.seckill.config.RabbitMQConfig;
import com.example.seckill.dto.SeckillMessage;
import com.example.seckill.entity.SeckillOrder;
import com.example.seckill.entity.SeckillProduct;
import com.example.seckill.mapper.SeckillOrderMapper;
import com.example.seckill.mapper.SeckillProductMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * 秒杀核心服务
 * <p>
 * 同步版链路：Redis 判断扣减 → 直接写库（会拖垮数据库）
 * 异步版链路：Redis 判断扣减 → 发 MQ → 立即返回"排队中" → 消费者慢慢写库
 */
@Slf4j
@Service
public class SeckillService {

    private static final String STOCK_KEY = "seckill:stock:";

    private static final String USERS_KEY = "seckill:users:";

    private static final String RESULT_KEY = "seckill:result:";

    private static final DefaultRedisScript<Long> SECKILL_SCRIPT;

    static {
        SECKILL_SCRIPT = new DefaultRedisScript<>();
        SECKILL_SCRIPT.setLocation(new ClassPathResource("lua/seckill.lua"));
        SECKILL_SCRIPT.setResultType(Long.class);
    }

    private final StringRedisTemplate redisTemplate;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    private final SeckillProductMapper seckillProductMapper;
    private final SeckillOrderMapper seckillOrderMapper;

    public SeckillService(StringRedisTemplate redisTemplate,
                          RabbitTemplate rabbitTemplate,
                          ObjectMapper objectMapper,
                          SeckillProductMapper seckillProductMapper,
                          SeckillOrderMapper seckillOrderMapper) {
        this.redisTemplate = redisTemplate;
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
        this.seckillProductMapper = seckillProductMapper;
        this.seckillOrderMapper = seckillOrderMapper;
    }

    // ------------------------------------------------------------------
    // 预热
    // ------------------------------------------------------------------

    public int preload(Long seckillId) {
        SeckillProduct sp = seckillProductMapper.selectById(seckillId);
        if (sp == null) {
            throw new BusinessException(ResultCode.PRODUCT_NOT_FOUND, "秒杀活动不存在");
        }

        redisTemplate.opsForValue().set(STOCK_KEY + seckillId, String.valueOf(sp.getStock()));
        redisTemplate.delete(USERS_KEY + seckillId);

        log.info("库存预热完成 | seckillId={} stock={}", seckillId, sp.getStock());
        return sp.getStock();
    }

    // ------------------------------------------------------------------
    // 查询库存
    // ------------------------------------------------------------------

    public int stock(Long seckillId) {
        String value = redisTemplate.opsForValue().get(STOCK_KEY + seckillId);
        if (value == null) {
            throw new BusinessException(ResultCode.SECKILL_NOT_START, "库存未预热，请先调用预热接口");
        }
        return Integer.parseInt(value);
    }

    // ------------------------------------------------------------------
    // 秒杀（异步下单）
    // ------------------------------------------------------------------

    public String seckill(Long seckillId, Long userId) {

        String stockKey = STOCK_KEY + seckillId;
        String usersKey = USERS_KEY + seckillId;

        // 1. Redis 原子判断 + 扣减
        Long result = redisTemplate.execute(SECKILL_SCRIPT, List.of(stockKey, usersKey), String.valueOf(userId));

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

        // 2. 发送 MQ，立刻返回，不等数据库
        String orderNo = UUID.randomUUID().toString().replace("-", "");
        SeckillMessage message = new SeckillMessage(userId, seckillId, orderNo);

        try {
            String payload = objectMapper.writeValueAsString(message);
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.SECKILL_EXCHANGE,
                    RabbitMQConfig.SECKILL_ROUTING_KEY,
                    payload);
            // 记一个"排队中"标记，方便前端轮询
            redisTemplate.opsForValue().set(RESULT_KEY + userId + ":" + seckillId, "QUEUING");

            log.info("秒杀请求已入队 | userId={} seckillId={} orderNo={}", userId, seckillId, orderNo);
        } catch (Exception e) {
            // 发消息失败必须回滚 Redis，否则会少卖
            redisTemplate.opsForValue().increment(stockKey);
            redisTemplate.opsForSet().remove(usersKey, String.valueOf(userId));
            log.error("发送 MQ 失败，已回滚 Redis | userId={} seckillId={}", userId, seckillId, e);
            throw new BusinessException(ResultCode.SYSTEM_ERROR, "下单失败，请重试");
        }

        return "抢购成功，正在排队生成订单";
    }

    // ------------------------------------------------------------------
    // 查询秒杀结果（前端轮询用）
    // ------------------------------------------------------------------

    public SeckillOrder result(Long seckillId, Long userId) {
        return seckillOrderMapper.selectOne(
                new LambdaQueryWrapper<SeckillOrder>()
                        .eq(SeckillOrder::getUserId, userId)
                        .eq(SeckillOrder::getSeckillId, seckillId));
    }
}
