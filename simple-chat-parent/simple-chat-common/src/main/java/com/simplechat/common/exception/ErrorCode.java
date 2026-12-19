package com.simplechat.common.exception;

/**
 * 业务错误码，httpStatus 用于全局异常处理输出真实 HTTP 状态码。
 */
public enum ErrorCode {

    PARAM_INVALID(40001, 400, "参数校验失败"),
    FILE_TOO_LARGE(40002, 400, "文件大小超出限制"),
    FILE_TYPE_NOT_ALLOWED(40003, 400, "文件类型不支持"),
    UNAUTHORIZED(40100, 401, "未登录或登录已过期"),
    FORBIDDEN(40300, 403, "无权执行该操作"),
    NOT_FOUND(40400, 404, "资源不存在"),
    CONFLICT(40900, 409, "状态冲突"),
    USERNAME_EXISTS(40901, 409, "用户名已存在"),
    CALL_NOT_FOUND(40410, 404, "通话不存在"),
    CALL_FORBIDDEN(40310, 403, "无权操作该通话"),
    CALL_STATE_INVALID(40910, 409, "当前通话状态不允许该操作"),
    CALL_BUSY(40911, 409, "通话忙线"),
    SYSTEM_ERROR(50000, 500, "系统异常");

    private final int code;
    private final int httpStatus;
    private final String message;

    ErrorCode(int code, int httpStatus, String message) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public String getMessage() {
        return message;
    }
}
