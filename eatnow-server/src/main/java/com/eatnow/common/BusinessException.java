package com.eatnow.common;

import lombok.Getter;

/** 业务异常：由全局异常处理器转换为 Result.fail(code, msg) */
@Getter
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(String message) {
        this(Result.ERROR, message);
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }
}
