package com.eatnow.module.employee.controller;

import com.eatnow.common.PageQuery;
import com.eatnow.common.PageResult;
import com.eatnow.common.Result;
import com.eatnow.module.employee.dto.EmployeeDTO;
import com.eatnow.module.employee.entity.AdminUser;
import com.eatnow.module.employee.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** 员工管理（SUPER / ADMIN 角色，路由鉴权见 SaTokenConfig） */
@Tag(name = "管理端-员工")
@RestController
@RequestMapping("/api/admin/employee")
@RequiredArgsConstructor
public class AdminEmployeeController {

    private final EmployeeService employeeService;

    @Operation(summary = "员工分页（SUPER 可选 shopId 过滤；ADMIN 仅本店）")
    @GetMapping("/page")
    public Result<PageResult<AdminUser>> page(PageQuery query,
                                              @RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) Long shopId) {
        return Result.ok(employeeService.page(query, keyword, shopId));
    }

    @Operation(summary = "新增员工（密码留空默认 123456）")
    @PostMapping
    public Result<AdminUser> create(@Valid @RequestBody EmployeeDTO dto) {
        return Result.ok(employeeService.create(dto));
    }

    @Operation(summary = "编辑员工")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody EmployeeDTO dto) {
        employeeService.update(id, dto);
        return Result.ok();
    }

    @Operation(summary = "启用/禁用")
    @PutMapping("/{id}/status/{status}")
    public Result<Void> status(@PathVariable Long id, @PathVariable Integer status) {
        employeeService.updateStatus(id, status);
        return Result.ok();
    }

    @Operation(summary = "重置密码为 123456")
    @PutMapping("/{id}/reset-password")
    public Result<Void> resetPassword(@PathVariable Long id) {
        employeeService.resetPassword(id);
        return Result.ok();
    }

    @Operation(summary = "删除员工")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        employeeService.delete(id);
        return Result.ok();
    }
}
