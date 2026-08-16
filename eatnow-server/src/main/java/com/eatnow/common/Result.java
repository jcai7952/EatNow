package com.eatnow.common;

import lombok.Data;

/**
 * 统一响应结构：code=0 成功；401 未登录；403 无权限；500 失败
 */
@Data
public class Result<T> {

    public static final int SUCCESS = 0;
    public static final int UNAUTHORIZED = 401;
    public static final int FORBIDDEN = 403;
    public static final int ERROR = 500;

    private int code;
    private String msg;
    private T data;

    public static <T> Result<T> ok() {
        return ok(null);
    }

    public static <T> Result<T> ok(T data) {
        Result<T> r = new Result<>();
        r.code = SUCCESS;
        r.msg = "操作成功";
        r.data = data;
        return r;
    }

    public static <T> Result<T> fail(String msg) {
        return fail(ERROR, msg);
    }

    public static <T> Result<T> fail(int code, String msg) {
        Result<T> r = new Result<>();
        r.code = code;
        r.msg = msg;
        return r;
    }
}
