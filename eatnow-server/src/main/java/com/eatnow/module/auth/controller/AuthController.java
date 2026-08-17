package com.eatnow.module.auth.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.eatnow.common.Result;
import com.eatnow.module.auth.dto.LoginVO;
import com.eatnow.module.auth.service.AuthService;
import com.eatnow.module.employee.entity.AdminUser;
import com.eatnow.module.rider.entity.Rider;
import com.eatnow.module.user.entity.AppUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "认证")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    public record AdminLoginReq(@NotBlank(message = "用户名不能为空") String username,
                                @NotBlank(message = "密码不能为空") String password) {}

    public record SmsCodeReq(@NotBlank(message = "手机号不能为空")
                             @Pattern(regexp = "^1\\d{10}$", message = "手机号格式不正确") String phone) {}

    public record PhoneLoginReq(@NotBlank(message = "手机号不能为空")
                                @Pattern(regexp = "^1\\d{10}$", message = "手机号格式不正确") String phone,
                                @NotBlank(message = "验证码不能为空") String code) {}

    public record WxLoginReq(@NotBlank(message = "code 不能为空") String code, String nickname, String avatar) {}

    @Operation(summary = "管理员登录")
    @PostMapping("/admin-login")
    public Result<LoginVO<AdminUser>> adminLogin(@Validated @RequestBody AdminLoginReq req) {
        return Result.ok(authService.adminLogin(req.username(), req.password()));
    }

    @Operation(summary = "发送短信验证码（mock 模式万能码 123456）")
    @PostMapping("/sms-code")
    public Result<Void> smsCode(@Validated @RequestBody SmsCodeReq req) {
        authService.sendSmsCode(req.phone());
        return Result.ok();
    }

    @Operation(summary = "手机号验证码登录（自动注册）")
    @PostMapping("/login-phone")
    public Result<LoginVO<AppUser>> loginPhone(@Validated @RequestBody PhoneLoginReq req) {
        return Result.ok(authService.loginByPhone(req.phone(), req.code()));
    }

    @Operation(summary = "微信小程序登录（mock 模式 openid = mock_ + code）")
    @PostMapping("/wx-login")
    public Result<LoginVO<AppUser>> wxLogin(@Validated @RequestBody WxLoginReq req) {
        return Result.ok(authService.wxLogin(req.code(), req.nickname(), req.avatar()));
    }

    @Operation(summary = "骑手手机号验证码登录（骑手须已录入且启用）→ {token, userInfo: rider}")
    @PostMapping("/rider-login")
    public Result<LoginVO<Rider>> riderLogin(@Validated @RequestBody PhoneLoginReq req) {
        return Result.ok(authService.riderLogin(req.phone(), req.code()));
    }

    @Operation(summary = "退出登录（管理端 / 顾客端通用）")
    @PostMapping("/logout")
    public Result<Void> logout() {
        StpUtil.logout();
        return Result.ok();
    }
}
