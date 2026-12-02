package com.example.seckill.controller;

import com.example.seckill.common.Result;
import com.example.seckill.service.SeckillService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/seckill")
public class SeckillController {

    private final SeckillService seckillService;

    public SeckillController(SeckillService seckillService) {
        this.seckillService = seckillService;
    }

    /**
     * 库存预热（活动开始前调用一次）
     * POST http://localhost:8080/api/seckill/preload/1
     */
    @PostMapping("/preload/{seckillId}")
    public Result<Integer> preload(@PathVariable Long seckillId) {
        return Result.success("预热完成", seckillService.preload(seckillId));
    }

    /**
     * 查询剩余库存
     * GET http://localhost:8080/api/seckill/stock/1
     */
    @GetMapping("/stock/{seckillId}")
    public Result<Integer> stock(@PathVariable Long seckillId) {
        return Result.success(seckillService.stock(seckillId));
    }

    /**
     * 执行秒杀
     * POST http://localhost:8080/api/seckill/1?userId=1001
     */
    @PostMapping("/{seckillId}")
    public Result<String> seckill(@PathVariable Long seckillId,
                                  @RequestParam Long userId) {
        return Result.success(seckillService.seckill(seckillId, userId));
    }
}
