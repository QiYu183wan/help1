package com.help.common;

import org.springframework.http.HttpStatus;

/**
 * 统一业务错误码。code 与 HTTP 状态分离，便于前端做业务分支。
 */
public enum ErrorCode {

    SUCCESS(0, "success", HttpStatus.OK),
    INVALID_PARAM(40001, "参数校验失败", HttpStatus.BAD_REQUEST),
    LOGIN_FAILED(40002, "用户名或密码错误", HttpStatus.BAD_REQUEST),
    UNAUTHORIZED(40100, "未登录或登录已失效", HttpStatus.UNAUTHORIZED),
    TOKEN_EXPIRED(40101, "登录已过期，请重新登录", HttpStatus.UNAUTHORIZED),
    FORBIDDEN(40300, "无权限执行该操作", HttpStatus.FORBIDDEN),
    ACCOUNT_DISABLED(40301, "账号已被禁用", HttpStatus.FORBIDDEN),
    NOT_FOUND(40400, "资源不存在", HttpStatus.NOT_FOUND),
    STATE_CONFLICT(40900, "当前状态不允许该操作", HttpStatus.CONFLICT),
    DUPLICATE_OPERATION(40901, "重复操作或数据冲突", HttpStatus.CONFLICT),
    INTERNAL_ERROR(50000, "服务器内部错误", HttpStatus.INTERNAL_SERVER_ERROR);

    private final int code;
    private final String message;
    private final HttpStatus httpStatus;

    ErrorCode(int code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
