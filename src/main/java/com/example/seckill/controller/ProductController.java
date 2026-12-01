package com.example.seckill.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.seckill.common.PageResult;
import com.example.seckill.common.Result;
import com.example.seckill.entity.Product;
import com.example.seckill.service.ProductService;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/product")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    /**
     * 全部商品（不分页，仅调试用）
     * http://localhost:8080/api/product/list
     */
    @GetMapping("/list")
    public Result<List<Product>> list() {
        return Result.success(productService.list());
    }

    /**
     * 分页查询
     * http://localhost:8080/api/product/page?pageNum=1&pageSize=2
     */
    @GetMapping("/page")
    public Result<PageResult<Product>> page(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {

        // pageSize 做个上限保护，防止有人传 pageSize=999999 把库打挂
        long safeSize = Math.min(Math.max(pageSize, 1), 100);
        long safeNum = Math.max(pageNum, 1);

        Page<Product> page = new Page<>(safeNum, safeSize);
        return Result.success(PageResult.of(productService.page(page)));
    }

    /**
     * 条件查询
     * http://localhost:8080/api/product/search?name=iPhone&minPrice=1000&maxPrice=6000
     */
    @GetMapping("/search")
    public Result<List<Product>> search(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice) {

        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();

        // 每个条件都带布尔开关：条件为空时该片段不会拼进 SQL
        wrapper.like(StringUtils.hasText(name), Product::getName, name)
               .ge(minPrice != null, Product::getPrice, minPrice)
               .le(maxPrice != null, Product::getPrice, maxPrice)
               .orderByDesc(Product::getId);

        return Result.success(productService.list(wrapper));
    }
}
