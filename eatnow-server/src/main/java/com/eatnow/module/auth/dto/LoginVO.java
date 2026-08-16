package com.eatnow.module.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 登录结果：token + 用户信息（管理员为 AdminUser，顾客为 AppUser） */
@Data
@AllArgsConstructor
public class LoginVO<T> {
    private String token;
    private T userInfo;
}
