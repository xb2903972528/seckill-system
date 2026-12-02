package com.example.seckill.controller;

import com.example.seckill.common.Result;
import com.example.seckill.common.UserContext;
import com.example.seckill.dto.LoginRequest;
import com.example.seckill.dto.LoginVO;
import com.example.seckill.dto.RegisterRequest;
import com.example.seckill.entity.User;
import com.example.seckill.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    /**
     * 注册
     * POST http://localhost:8080/api/user/register
     * {"username":"xubo","password":"123456"}
     */
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterRequest request) {
        userService.register(request.getUsername(), request.getPassword());
        return Result.success();
    }

    /**
     * 登录，返回 token
     * POST http://localhost:8080/api/user/login
     * {"username":"xubo","password":"123456"}
     */
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest request) {
        return Result.success(userService.login(request.getUsername(), request.getPassword()));
    }

    /**
     * 获取当前登录用户（需要带 token）
     * GET http://localhost:8080/api/user/me
     */
    @GetMapping("/me")
    public Result<User> me() {
        return Result.success(userService.currentUser(UserContext.get()));
    }
}
