package com.example.seckill.common;

/**
 * 业务状态码枚举
 * <p>
 * 约定：
 * 200-299 成功
 * 400-499 客户端错误（参数、权限、资源不存在）
 * 500-599 服务端错误（系统异常、业务失败）
 * <p>
 * 业务码是自己定义的，和 HTTP 状态码是两套东西。
 * HTTP 200 表示"请求成功到达服务端"，body 里的 code 才表示"业务是否成功"。
 */
public enum ResultCode {

    // ---------- 成功 ----------
    SUCCESS(200, "成功"),

    // ---------- 客户端错误 ----------
    PARAM_ERROR(400, "参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "没有权限访问"),
    NOT_FOUND(404, "请求的资源不存在"),
    METHOD_NOT_ALLOWED(405, "请求方法不支持"),

    // ---------- 服务端错误 ----------
    SYSTEM_ERROR(500, "系统繁忙，请稍后重试"),

    // ---------- 业务错误（秒杀场景） ----------
    STOCK_EMPTY(501, "商品库存不足"),
    REPEAT_SECKILL(502, "请勿重复下单"),
    SECKILL_NOT_START(503, "秒杀活动尚未开始"),
    SECKILL_END(504, "秒杀活动已结束"),
    PRODUCT_NOT_FOUND(505, "商品不存在");

    private final int code;

    private final String msg;

    ResultCode(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public int getCode() {
        return code;
    }

    public String getMsg() {
        return msg;
    }

}
