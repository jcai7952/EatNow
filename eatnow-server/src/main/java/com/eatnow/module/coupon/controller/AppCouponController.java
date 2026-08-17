package com.eatnow.module.coupon.controller;

import com.eatnow.common.LoginHelper;
import com.eatnow.common.Result;
import com.eatnow.module.coupon.entity.Coupon;
import com.eatnow.module.coupon.entity.UserCoupon;
import com.eatnow.module.coupon.service.CouponService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Tag(name = "顾客端-优惠券")
@RestController
@RequestMapping("/api/app/coupon")
@RequiredArgsConstructor
public class AppCouponController {

    private final CouponService couponService;

    @Operation(summary = "领券中心（当前门店 + 全店通用；含 receivedCount/canReceive）")
    @GetMapping("/center")
    public Result<List<Coupon>> center() {
        return Result.ok(couponService.center(LoginHelper.userId()));
    }

    @Operation(summary = "领取优惠券")
    @PostMapping("/{couponId}/receive")
    public Result<UserCoupon> receive(@PathVariable Long couponId) {
        return Result.ok(couponService.receive(LoginHelper.userId(), couponId));
    }

    @Operation(summary = "我的优惠券 ?status=0|1|2（不传全部）")
    @GetMapping("/mine")
    public Result<List<UserCoupon>> mine(@RequestParam(required = false) Integer status) {
        return Result.ok(couponService.mine(LoginHelper.userId(), status));
    }

    @Operation(summary = "当前门店本单可用券 ?amount=商品金额")
    @GetMapping("/usable")
    public Result<List<UserCoupon>> usable(@RequestParam(required = false) BigDecimal amount) {
        return Result.ok(couponService.usable(LoginHelper.userId(), amount));
    }
}
