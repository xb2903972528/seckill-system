package com.example.seckill.common;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 全局错误控制器
 * <p>
 * 为什么需要它：
 * {@link GlobalExceptionHandler} 只能接住"进入了 Controller 之后"抛出的异常。
 * 像"访问一个不存在的路径（404）"这种情况，请求根本没进 Controller，
 * 是 Servlet 容器直接转发到 /error 的，所以 @ControllerAdvice 接不到。
 * <p>
 * 这里接管 /error，保证 404、405 这类错误也返回我们的统一 JSON 结构，
 * 而不是 Spring Boot 默认的 Whitelabel 错误页。
 */
@RestController
public class GlobalErrorController implements ErrorController {

    @RequestMapping("/error")
    public Result<Void> handleError(HttpServletRequest request) {
        Object statusObj = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int status = statusObj == null ? 500 : Integer.parseInt(statusObj.toString());

        return switch (status) {
            case 400 -> Result.<Void>fail(ResultCode.PARAM_ERROR);
            case 401 -> Result.<Void>fail(ResultCode.UNAUTHORIZED);
            case 403 -> Result.<Void>fail(ResultCode.FORBIDDEN);
            case 404 -> Result.<Void>fail(ResultCode.NOT_FOUND);
            case 405 -> Result.<Void>fail(ResultCode.METHOD_NOT_ALLOWED);
            default -> Result.<Void>fail(status, "系统繁忙，请稍后重试");
        };
    }

}
