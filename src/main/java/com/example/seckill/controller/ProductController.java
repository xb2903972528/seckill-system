package com.example.seckill.controller;

import com.example.seckill.common.Result;
import com.example.seckill.entity.Product;
import com.example.seckill.service.ProductService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/product")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    /**
     * 商品列表
     * 访问：http://localhost:8080/api/product/list
     */
    @GetMapping("/list")
    public Result<List<Product>> list() {
        return Result.success(productService.list());
    }
}
