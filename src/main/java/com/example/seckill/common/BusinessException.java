package com.example.seckill.common;

import lombok.Getter;

/**
 * 业务异常
 * <p>
 * 用法：在 service 层发现业务不满足时直接 throw，不要自己 return 错误码。
 * <pre>
 *     if (stock &lt;= 0) {
 *         throw new BusinessException(ResultCode.STOCK_EMPTY);
 *     }
 * </pre>
 * <p>
 * 为什么继承 RuntimeException：Spring 默认只对 RuntimeException 做事务回滚，
 * 且不需要在方法签名上声明 throws，代码更干净。
 */
@Getter
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 业务状态码 */
    private final int code;

    public BusinessException(ResultCode resultCode) {
        super(resultCode.getMsg());
        this.code = resultCode.getCode();
    }

    public BusinessException(ResultCode resultCode, String msg) {
        super(msg);
        this.code = resultCode.getCode();
    }

    public BusinessException(int code, String msg) {
        super(msg);
        this.code = code;
    }

}
