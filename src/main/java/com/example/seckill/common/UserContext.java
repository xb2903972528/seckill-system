package com.example.seckill.common;

/**
 * 当前登录用户上下文
 * <p>
 * 拦截器解析 JWT 后把 userId 放进来，Controller / Service 直接取，
 * 不用每一层都传 userId 参数。
 * <p>
 * 注意：必须用 ThreadLocal，不能用一个普通静态变量 —— Tomcat 是多线程的，
 * 用静态变量会导致用户 A 拿到用户 B 的 userId。
 * 并且一定要在请求结束时 clear()，否则线程复用会造成内存泄漏和数据串号。
 */
public class UserContext {

    private static final ThreadLocal<Long> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(Long userId) {
        HOLDER.set(userId);
    }

    public static Long get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
