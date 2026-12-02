package com.example.seckill.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.seckill.entity.SeckillProduct;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SeckillProductMapper extends BaseMapper<SeckillProduct> {

    /**
     * 数据库层扣减库存，作为 Redis 之后的兜底。
     * <p>
     * {@code stock > 0} 这个条件放在 SQL 里，是最后一道防超卖的保险：
     * 即使 Redis 出了问题，这里也不可能把库存扣成负数。
     *
     * @return 影响行数，0 表示库存不足
     */
    @Update("UPDATE t_seckill_product SET stock = stock - 1 WHERE id = #{id} AND stock > 0")
    int deductStock(@Param("id") Long id);
}
