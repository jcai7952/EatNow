package com.eatnow.module.shop.controller;

import com.eatnow.common.Result;
import com.eatnow.module.shop.entity.Shop;
import com.eatnow.module.shop.service.ShopService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@Tag(name = "顾客端-门店")
@RestController
@RequestMapping("/api/app/shop")
@RequiredArgsConstructor
public class AppShopController {

    private final ShopService shopService;

    @Operation(summary = "当前门店信息（公开，按 X-Shop-Id；含 rating/reviewCount/deliveryRangeKm/经纬度）")
    @GetMapping("/config")
    public Result<Shop> config() {
        Shop shop = shopService.current();
        shopService.fillRating(List.of(shop));
        return Result.ok(shop);
    }

    @Operation(summary = "门店列表（公开）：启用门店按距离升序，无坐标排后 → distanceKm|null")
    @GetMapping("/list")
    public Result<List<Shop>> list(@RequestParam(required = false) BigDecimal lng,
                                   @RequestParam(required = false) BigDecimal lat) {
        return Result.ok(shopService.listForApp(lng, lat));
    }
}
