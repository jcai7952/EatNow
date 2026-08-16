package com.eatnow.module.user.controller;

import com.eatnow.common.LoginHelper;
import com.eatnow.common.Result;
import com.eatnow.module.user.entity.AppUser;
import com.eatnow.module.user.service.AppUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Tag(name = "顾客端-个人信息")
@RestController
@RequestMapping("/api/app/user")
@RequiredArgsConstructor
public class AppUserController {

    private final AppUserService appUserService;

    public record ProfileReq(String nickname, String avatar, Integer gender,
                             @Pattern(regexp = "^$|^1\\d{10}$", message = "手机号格式不正确") String phone) {}

    @Operation(summary = "当前顾客信息")
    @GetMapping("/info")
    public Result<AppUser> info() {
        return Result.ok(appUserService.requireById(LoginHelper.userId()));
    }

    @Operation(summary = "修改资料")
    @PutMapping("/info")
    public Result<AppUser> update(@Validated @RequestBody ProfileReq req) {
        Long userId = LoginHelper.userId();
        appUserService.updateProfile(userId, req.nickname(), req.avatar(), req.gender(), req.phone());
        return Result.ok(appUserService.requireById(userId));
    }
}
