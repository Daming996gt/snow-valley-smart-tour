package com.snowvalley.common;

import org.springframework.http.HttpStatus;

/**
 * 业务响应码。code 为响应体外层业务码，httpStatus 为实际 HTTP 状态码。
 */
public enum ResultCode {

    SUCCESS(200, HttpStatus.OK, "success"),

    BAD_REQUEST(400, HttpStatus.BAD_REQUEST, "请求参数不合法"),
    UNAUTHORIZED(401, HttpStatus.UNAUTHORIZED, "未登录或令牌已失效"),
    FORBIDDEN(403, HttpStatus.FORBIDDEN, "权限不足"),
    NOT_FOUND(404, HttpStatus.NOT_FOUND, "资源不存在"),
    METHOD_NOT_ALLOWED(405, HttpStatus.METHOD_NOT_ALLOWED, "请求方法不支持"),

    /** 项目数量超过 8 个，HTTP 400。 */
    TOO_MANY_ATTRACTIONS(1001, HttpStatus.BAD_REQUEST, "项目数量超过上限 8 个"),
    /** 时长内无可行路线，HTTP 200。 */
    NO_FEASIBLE_ROUTE(1002, HttpStatus.OK, "当前时长内无法完成所选项目"),

    CROWD_DATA_INVALID(2001, HttpStatus.BAD_REQUEST, "客流数据不合法"),
    AREA_NOT_FOUND(2002, HttpStatus.OK, "区域不存在"),

    INTERNAL_ERROR(500, HttpStatus.INTERNAL_SERVER_ERROR, "服务暂时不可用，请稍后重试");

    private final int code;
    private final HttpStatus httpStatus;
    private final String message;

    ResultCode(int code, HttpStatus httpStatus, String message) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public String getMessage() {
        return message;
    }
}
