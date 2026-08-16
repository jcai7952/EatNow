package com.eatnow.module.shop.controller;

import com.eatnow.common.Result;
import com.eatnow.module.shop.entity.ShopConfig;
import com.eatnow.module.shop.service.ShopService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Tag(name = "管理端-门店")
@RestController
@RequestMapping("/api/admin/shop")
@RequiredArgsConstructor
public class AdminShopController {

    private final ShopService shopService;

    public record OpenStatusReq(@NotNull(message = "openStatus 不能为空") Integer openStatus) {}

    @Operation(summary = "门店配置")
    @GetMapping("/config")
    public Result<ShopConfig> config() {
        return Result.ok(shopService.getConfig());
    }

    @Operation(summary = "修改门店配置（ADMIN）")
    @PutMapping("/config")
    public Result<ShopConfig> update(@Valid @RequestBody ShopConfig config) {
        return Result.ok(shopService.updateConfig(config));
    }

    @Operation(summary = "切换营业状态")
    @PutMapping("/status")
    public Result<Void> status(@Validated @RequestBody OpenStatusReq req) {
        shopService.updateOpenStatus(req.openStatus());
        return Result.ok();
    }
}
