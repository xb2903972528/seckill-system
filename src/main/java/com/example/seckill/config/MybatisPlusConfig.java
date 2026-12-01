package com.example.seckill.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 配置
 * <p>
 * 分页插件必须显式注册，否则 page() 不会加 LIMIT，会一次查出全表数据
 * （而且不报错，非常隐蔽）。
 * <p>
 * 注意：MyBatis-Plus 3.5.9 之后，PaginationInnerInterceptor 被拆到了
 * mybatis-plus-jsqlparser 依赖里，只引 starter 是不够的。
 */
@Configuration
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
