package com.snowvalley.common;

/**
 * 可预期的业务异常，由全局异常处理器转换为统一响应。
 */
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final ResultCode resultCode;
    private final transient Object data;

    public BusinessException(ResultCode resultCode) {
        this(resultCode, resultCode.getMessage(), null);
    }

    public BusinessException(ResultCode resultCode, String message) {
        this(resultCode, message, null);
    }

    public BusinessException(ResultCode resultCode, String message, Object data) {
        super(message);
        this.resultCode = resultCode;
        this.data = data;
    }

    public ResultCode getResultCode() {
        return resultCode;
    }

    public Object getData() {
        return data;
    }
}
