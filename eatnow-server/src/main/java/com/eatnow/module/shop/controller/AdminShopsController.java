package com.eatnow.module.shop.controller;

import com.eatnow.common.Result;
import com.eatnow.module.shop.entity.Shop;
import com.eatnow.module.shop.service.ShopService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 门店管理（写操作 SUPER；GET 列表对 ADMIN/STAFF 仅返回本店，用于切换器） */
@Tag(name = "管理端-门店管理")
@RestController
@RequestMapping("/api/admin/shops")
@RequiredArgsConstructor
public class AdminShopsController {

    private final ShopService shopService;

    @Operation(summary = "门店列表（SUPER 全部；ADMIN/STAFF 仅本店）")
    @GetMapping
    public Result<List<Shop>> list() {
        return Result.ok(shopService.listForAdmin());
    }

    @Operation(summary = "新增门店（SUPER）")
    @PostMapping
    public Result<Shop> create(@Valid @RequestBody Shop shop) {
        return Result.ok(shopService.create(shop));
    }

    @Operation(summary = "编辑门店（SUPER）")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody Shop shop) {
        shopService.update(id, shop);
        return Result.ok();
    }

    @Operation(summary = "启用/停用（SUPER）")
    @PutMapping("/{id}/status/{status}")
    public Result<Void> status(@PathVariable Long id, @PathVariable Integer status) {
        shopService.updateStatus(id, status);
        return Result.ok();
    }

    @Operation(summary = "删除门店（SUPER；有订单则拒绝）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        shopService.delete(id);
        return Result.ok();
    }
}
