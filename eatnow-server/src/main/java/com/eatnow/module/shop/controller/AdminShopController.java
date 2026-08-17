package com.eatnow.module.shop.controller;

import com.eatnow.common.Result;
import com.eatnow.module.print.service.PrinterService;
import com.eatnow.module.shop.entity.Shop;
import com.eatnow.module.shop.service.ShopService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 当前门店（由 X-Shop-Id / 登录人所属门店决定） */
@Tag(name = "管理端-门店")
@RestController
@RequestMapping("/api/admin/shop")
@RequiredArgsConstructor
public class AdminShopController {

    private final ShopService shopService;
    private final PrinterService printerService;

    public record OpenStatusReq(@NotNull(message = "openStatus 不能为空") Integer openStatus) {}

    @Operation(summary = "当前门店配置（含 rating/reviewCount/qrBaseUrl）")
    @GetMapping("/config")
    public Result<Shop> config() {
        return Result.ok(shopService.currentConfig());
    }

    @Operation(summary = "修改当前门店配置（SUPER/ADMIN）")
    @PutMapping("/config")
    public Result<Shop> update(@Valid @RequestBody Shop config) {
        return Result.ok(shopService.updateCurrentConfig(config));
    }

    @Operation(summary = "切换营业状态")
    @PutMapping("/status")
    public Result<Void> status(@Validated @RequestBody OpenStatusReq req) {
        shopService.updateOpenStatus(req.openStatus());
        return Result.ok();
    }

    @Operation(summary = "云打印机测试打印（当前门店）→ {provider, status, response}")
    @PostMapping("/printer/test")
    public Result<Map<String, Object>> printerTest() {
        return Result.ok(printerService.printTest(shopService.current().getId()));
    }
}
