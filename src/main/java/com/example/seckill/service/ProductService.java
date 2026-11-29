package com.example.seckill.service;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.example.seckill.entity.Product;
import com.example.seckill.mapper.ProductMapper;
import org.springframework.stereotype.Service;

/**
 * 继承 ServiceImpl 后，自动获得 list / getById / save / updateById / removeById 等方法
 * <p>
 * 注意：MyBatis-Plus 3.5.18 起，ServiceImpl 的包从
 * com.baomidou.mybatisplus.extension.service.impl
 * 改成了
 * com.baomidou.mybatisplus.spring.service.impl
 */
@Service
public class ProductService extends ServiceImpl<ProductMapper, Product> {
}
