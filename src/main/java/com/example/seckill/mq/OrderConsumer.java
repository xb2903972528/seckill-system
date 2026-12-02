package com.example.seckill.mq;

import com.example.seckill.config.RabbitMQConfig;
import com.example.seckill.dto.SeckillMessage;
import com.example.seckill.entity.SeckillOrder;
import com.example.seckill.mapper.SeckillOrderMapper;
import com.example.seckill.mapper.SeckillProductMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

/**
 * 秒杀订单消费者
 * <p>
 * 职责：把「瞬时的高并发写库」变成「按消费能力匀速写库」，也就是削峰。
 * <p>
 * 幂等性保证（消息可能重复投递）：
 *   1. 先按 (userId, seckillId) 查订单，存在则直接返回，不重复扣减
 *   2. 数据库唯一索引 uk_user_seckill 兜底
 */
@Slf4j
@Component
public class OrderConsumer {

    private final ObjectMapper objectMapper;
    private final SeckillProductMapper seckillProductMapper;
    private final SeckillOrderMapper seckillOrderMapper;

    public OrderConsumer(ObjectMapper objectMapper,
                         SeckillProductMapper seckillProductMapper,
                         SeckillOrderMapper seckillOrderMapper) {
        this.objectMapper = objectMapper;
        this.seckillProductMapper = seckillProductMapper;
        this.seckillOrderMapper = seckillOrderMapper;
    }

    @RabbitListener(queues = RabbitMQConfig.SECKILL_QUEUE)
    public void onMessage(String payload) {
        SeckillMessage msg;
        try {
            msg = objectMapper.readValue(payload, SeckillMessage.class);
        } catch (Exception e) {
            log.error("消息解析失败，丢弃 | payload={}", payload, e);
            return;
        }

        Long seckillId = msg.getSeckillId();
        Long userId = msg.getUserId();

        // 幂等 1：已经下过单就直接返回
        boolean exists = seckillOrderMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SeckillOrder>()
                        .eq(SeckillOrder::getUserId, userId)
                        .eq(SeckillOrder::getSeckillId, seckillId)) > 0;
        if (exists) {
            log.info("订单已存在，跳过 | userId={} seckillId={}", userId, seckillId);
            return;
        }

        // 数据库兜底扣减
        int rows = seckillProductMapper.deductStock(seckillId);
        if (rows == 0) {
            log.error("数据库库存不足，扣减失败 | userId={} seckillId={}", userId, seckillId);
            return;
        }

        SeckillOrder order = new SeckillOrder();
        order.setOrderNo(msg.getOrderNo());
        order.setUserId(userId);
        order.setSeckillId(seckillId);
        order.setStatus(0);

        try {
            seckillOrderMapper.insert(order);
            log.info("异步下单成功 | userId={} seckillId={} orderNo={}", userId, seckillId, msg.getOrderNo());
        } catch (DuplicateKeyException e) {
            // 幂等 2：唯一索引兜底，说明已经落过库
            log.warn("重复消息，订单已存在 | userId={} seckillId={}", userId, seckillId);
        }
    }
}
