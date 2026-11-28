package com.example.seckill.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UserDTO {

    private Long id;

    /** 演示参数校验：为空时会被 GlobalExceptionHandler 捕获并返回 400 */
    @NotBlank(message = "用户名不能为空")
    private String username;

}
