package com.eatnow.module.cart.controller;

import com.eatnow.common.LoginHelper;
import com.eatnow.common.Result;
import com.eatnow.module.cart.dto.CartItemDTO;
import com.eatnow.module.cart.entity.CartItem;
import com.eatnow.module.cart.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 服务端购物车（当前门店，按 X-Shop-Id） */
@Tag(name = "顾客端-购物车")
@RestController
@RequestMapping("/api/app/cart")
@RequiredArgsConstructor
public class AppCartController {

    private final CartService cartService;

    public record NumberReq(@NotNull(message = "number 不能为空") Integer number) {}
    public record SyncReq(List<CartItemDTO> items) {}

    @Operation(summary = "当前门店购物车 → items")
    @GetMapping
    public Result<List<CartItem>> list() {
        return Result.ok(cartService.list(LoginHelper.userId()));
    }

    @Operation(summary = "加入 {dishId|setmealId, flavor?, number(可负数)}：同菜同口味合并，≤0 删除 → items")
    @PostMapping("/add")
    public Result<List<CartItem>> add(@Valid @RequestBody CartItemDTO dto) {
        return Result.ok(cartService.add(LoginHelper.userId(), dto));
    }

    @Operation(summary = "设置数量 {number}（≤0 删除）→ items")
    @PutMapping("/{id}")
    public Result<List<CartItem>> update(@PathVariable Long id, @Validated @RequestBody NumberReq req) {
        return Result.ok(cartService.updateNumber(LoginHelper.userId(), id, req.number()));
    }

    @Operation(summary = "删除一项 → items")
    @DeleteMapping("/{id}")
    public Result<List<CartItem>> delete(@PathVariable Long id) {
        return Result.ok(cartService.delete(LoginHelper.userId(), id));
    }

    @Operation(summary = "清空当前门店购物车")
    @DeleteMapping
    public Result<Void> clear() {
        cartService.clear(LoginHelper.userId());
        return Result.ok();
    }

    @Operation(summary = "登录时合并本地购物车 {items:[{dishId|setmealId, flavor, number}]} → items")
    @PostMapping("/sync")
    public Result<List<CartItem>> sync(@RequestBody(required = false) SyncReq req) {
        return Result.ok(cartService.sync(LoginHelper.userId(), req == null ? null : req.items()));
    }
}
