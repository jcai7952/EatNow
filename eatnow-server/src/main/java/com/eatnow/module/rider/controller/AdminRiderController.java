package com.eatnow.module.rider.controller;

import com.eatnow.common.PageQuery;
import com.eatnow.common.PageResult;
import com.eatnow.common.Result;
import com.eatnow.module.rider.entity.Rider;
import com.eatnow.module.rider.service.RiderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** 骑手管理（当前门店；SUPER / ADMIN，路由鉴权见 SaTokenConfig） */
@Tag(name = "管理端-骑手")
@RestController
@RequestMapping("/api/admin/rider")
@RequiredArgsConstructor
public class AdminRiderController {

    private final RiderService riderService;

    @Operation(summary = "骑手分页 ?keyword（姓名/手机）")
    @GetMapping("/page")
    public Result<PageResult<Rider>> page(PageQuery query, @RequestParam(required = false) String keyword) {
        return Result.ok(riderService.page(query, keyword));
    }

    @Operation(summary = "新增骑手（归属当前门店）")
    @PostMapping
    public Result<Rider> create(@Valid @RequestBody Rider rider) {
        return Result.ok(riderService.create(rider));
    }

    @Operation(summary = "编辑骑手")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody Rider rider) {
        riderService.update(id, rider);
        return Result.ok();
    }

    @Operation(summary = "启用/禁用")
    @PutMapping("/{id}/status/{status}")
    public Result<Void> status(@PathVariable Long id, @PathVariable Integer status) {
        riderService.updateStatus(id, status);
        return Result.ok();
    }

    @Operation(summary = "删除骑手（无配送中订单时）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        riderService.delete(id);
        return Result.ok();
    }
}
