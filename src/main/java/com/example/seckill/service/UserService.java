package com.example.seckill.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.example.seckill.common.BusinessException;
import com.example.seckill.common.ResultCode;
import com.example.seckill.dto.LoginVO;
import com.example.seckill.entity.User;
import com.example.seckill.mapper.UserMapper;
import com.example.seckill.util.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class UserService extends ServiceImpl<UserMapper, User> {

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private final JwtUtil jwtUtil;

    public UserService(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    /** 注册 */
    public void register(String username, String password) {
        boolean exists = count(new LambdaQueryWrapper<User>().eq(User::getUsername, username)) > 0;
        if (exists) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "用户名已存在");
        }

        User user = new User();
        user.setUsername(username);
        // BCrypt 每次加密结果都不一样（自带随机盐），所以只能用它自己的 matches 校验，不能直接比字符串
        user.setPassword(passwordEncoder.encode(password));
        save(user);

        log.info("用户注册成功 | id={} username={}", user.getId(), username);
    }

    /** 登录，返回 token */
    public LoginVO login(String username, String password) {
        User user = getOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (user == null) {
            // 不提示"用户不存在"，避免被用来枚举账号
            throw new BusinessException(ResultCode.PARAM_ERROR, "用户名或密码错误");
        }
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "用户名或密码错误");
        }

        String token = jwtUtil.generate(user.getId(), user.getUsername());
        log.info("用户登录成功 | id={} username={}", user.getId(), username);
        return new LoginVO(token, user.getId(), user.getUsername());
    }

    /** 查询当前登录用户 */
    public User currentUser(Long userId) {
        User user = getById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return user;
    }
}
