package com.eatnow.module.shop.controller;

import com.eatnow.common.Result;
import com.eatnow.module.shop.entity.ShopConfig;
import com.eatnow.module.shop.service.ShopService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "顾客端-门店")
@RestController
@RequestMapping("/api/app/shop")
@RequiredArgsConstructor
public class AppShopController {

    private final ShopService shopService;

    @Operation(summary = "门店信息（公开）")
    @GetMapping("/config")
    public Result<ShopConfig> config() {
        return Result.ok(shopService.getConfig());
    }
}
