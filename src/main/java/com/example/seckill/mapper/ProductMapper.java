package com.example.seckill.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.seckill.entity.Product;
import org.apache.ibatis.annotations.Mapper;

/**
 * 继承 BaseMapper 后，自动获得 insert / deleteById / updateById / selectList 等 CRUD 方法
 */
@Mapper
public interface ProductMapper extends BaseMapper<Product> {
}
