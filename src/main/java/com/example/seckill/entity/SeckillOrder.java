package com.example.seckill.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 秒杀订单实体 → 表 t_seckill_order
 * <p>
 * 表上有唯一索引 uk_user_seckill (user_id, seckill_id)，
 * 这是防重复下单的最后一道防线。
 */
@Data
public class SeckillOrder {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;

    private Long userId;

    private Long seckillId;

    /** 0 待支付 / 1 已支付 / 2 已取消 */
    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
