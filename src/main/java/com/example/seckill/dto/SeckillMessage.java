package com.example.seckill.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 秒杀下单消息体
 * <p>
 * 注意：必须有无参构造，反序列化需要。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SeckillMessage {

    private Long userId;

    private Long seckillId;

    /** 预生成的订单号，保证消息重投时不会生成新订单 */
    private String orderNo;
}
