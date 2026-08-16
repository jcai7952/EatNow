package com.eatnow.module.user.controller;

import com.eatnow.common.PageQuery;
import com.eatnow.common.PageResult;
import com.eatnow.common.Result;
import com.eatnow.module.user.entity.AppUser;
import com.eatnow.module.user.service.AppUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "管理端-顾客")
@RestController
@RequestMapping("/api/admin/customer")
@RequiredArgsConstructor
public class AdminCustomerController {

    private final AppUserService appUserService;

    @Operation(summary = "顾客分页")
    @GetMapping("/page")
    public Result<PageResult<AppUser>> page(PageQuery query, @RequestParam(required = false) String keyword) {
        return Result.ok(appUserService.page(query, keyword));
    }

    @Operation(summary = "启用/禁用顾客")
    @PutMapping("/{id}/status/{status}")
    public Result<Void> status(@PathVariable Long id, @PathVariable Integer status) {
        appUserService.updateStatus(id, status);
        return Result.ok();
    }
}
