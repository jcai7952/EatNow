package com.eatnow.module.employee.controller;

import com.eatnow.common.LoginHelper;
import com.eatnow.common.Result;
import com.eatnow.module.employee.entity.AdminUser;
import com.eatnow.module.employee.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/** 当前登录管理员 */
@Tag(name = "管理端-个人")
@RestController
@RequestMapping("/api/admin/profile")
@RequiredArgsConstructor
public class AdminProfileController {

    private final EmployeeService employeeService;

    public record ChangePasswordReq(@NotBlank(message = "原密码不能为空") String oldPassword,
                                    @NotBlank(message = "新密码不能为空") @Size(min = 6, max = 30, message = "新密码长度 6-30") String newPassword) {}

    @Operation(summary = "当前管理员信息（含 role / shopId / shopName）")
    @GetMapping
    public Result<AdminUser> profile() {
        return Result.ok(employeeService.profile(LoginHelper.adminId()));
    }

    @Operation(summary = "修改密码")
    @PutMapping("/password")
    public Result<Void> changePassword(@Validated @RequestBody ChangePasswordReq req) {
        employeeService.changePassword(LoginHelper.adminId(), req.oldPassword(), req.newPassword());
        return Result.ok();
    }
}
