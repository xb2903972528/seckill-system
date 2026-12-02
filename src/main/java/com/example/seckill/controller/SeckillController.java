package com.example.seckill.controller;

import com.example.seckill.common.Result;
import com.example.seckill.common.UserContext;
import com.example.seckill.entity.SeckillOrder;
import com.example.seckill.service.SeckillService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/seckill")
public class SeckillController {

    private final SeckillService seckillService;

    public SeckillController(SeckillService seckillService) {
        this.seckillService = seckillService;
    }

    /**
     * 库存预热（需要登录）
     * POST http://localhost:8080/api/seckill/preload/1
     */
    @PostMapping("/preload/{seckillId}")
    public Result<Integer> preload(@PathVariable Long seckillId) {
        return Result.success("预热完成", seckillService.preload(seckillId));
    }

    /**
     * 查询剩余库存（需要登录）
     * GET http://localhost:8080/api/seckill/stock/1
     */
    @GetMapping("/stock/{seckillId}")
    public Result<Integer> stock(@PathVariable Long seckillId) {
        return Result.success(seckillService.stock(seckillId));
    }

    /**
     * 执行秒杀（需要登录）—— 异步下单，立即返回
     * POST http://localhost:8080/api/seckill/1
     */
    @PostMapping("/{seckillId}")
    public Result<String> seckill(@PathVariable Long seckillId) {
        return Result.success(seckillService.seckill(seckillId, UserContext.get()));
    }

    /**
     * 查询秒杀结果（需要登录）—— 前端轮询这个接口
     * GET http://localhost:8080/api/seckill/result/1
     */
    @GetMapping("/result/{seckillId}")
    public Result<SeckillOrder> result(@PathVariable Long seckillId) {
        SeckillOrder order = seckillService.result(seckillId, UserContext.get());
        if (order == null) {
            return Result.success("排队中，请稍后查询", null);
        }
        return Result.success("抢购成功", order);
    }
}
