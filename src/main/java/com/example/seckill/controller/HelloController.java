package com.example.seckill.controller;

import com.example.seckill.common.BusinessException;
import com.example.seckill.common.Result;
import com.example.seckill.common.ResultCode;
import com.example.seckill.dto.UserDTO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 骨架验证用 Controller
 * 后续业务接口会拆分到各自的 Controller 里
 */
@RestController
public class HelloController {

    /** 1. 最基础的连通性验证 */
    @GetMapping("/hello")
    public Result<String> hello() {
        return Result.success("Spring Boot 3.5.16 + JDK 25 跑通了");
    }

    /** 2. 验证 Lombok：返回体里有 id / username 说明 getter 被生成了 */
    @GetMapping("/lombok")
    public Result<UserDTO> lombokTest() {
        UserDTO user = new UserDTO();
        user.setId(1L);
        user.setUsername("xuboo");
        return Result.success(user);
    }

    /** 3. 验证业务异常：抛出的 501 会被 GlobalExceptionHandler 转成统一 JSON */
    @GetMapping("/test/business-error")
    public Result<Void> businessError() {
        throw new BusinessException(ResultCode.STOCK_EMPTY);
    }

    /** 4. 验证兜底异常：除零会走 Exception 分支，返回 500 */
    @GetMapping("/test/system-error")
    public Result<Void> systemError() {
        int zero = 0;
        int result = 1 / zero;
        return Result.success();
    }

    /** 5. 验证参数校验：username 为空时返回 400 + 具体提示 */
    @PostMapping("/test/param")
    public Result<UserDTO> param(@Valid @RequestBody UserDTO user) {
        return Result.success("参数校验通过", user);
    }

}
