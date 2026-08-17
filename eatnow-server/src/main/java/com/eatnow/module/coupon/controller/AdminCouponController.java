package com.eatnow.module.coupon.controller;

import com.eatnow.common.PageQuery;
import com.eatnow.common.PageResult;
import com.eatnow.common.Result;
import com.eatnow.module.coupon.entity.Coupon;
import com.eatnow.module.coupon.entity.UserCoupon;
import com.eatnow.module.coupon.service.CouponService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** 优惠券管理（SUPER / ADMIN，路由鉴权见 SaTokenConfig） */
@Tag(name = "管理端-优惠券")
@RestController
@RequestMapping("/api/admin/coupon")
@RequiredArgsConstructor
public class AdminCouponController {

    private final CouponService couponService;

    @Operation(summary = "优惠券分页 ?name&status")
    @GetMapping("/page")
    public Result<PageResult<Coupon>> page(PageQuery query,
                                           @RequestParam(required = false) String name,
                                           @RequestParam(required = false) Integer status) {
        return Result.ok(couponService.page(query, name, status));
    }

    @Operation(summary = "新增优惠券（shopId 为空=全部门店，ADMIN 强制本店）")
    @PostMapping
    public Result<Coupon> create(@Valid @RequestBody Coupon coupon) {
        return Result.ok(couponService.create(coupon));
    }

    @Operation(summary = "编辑优惠券")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody Coupon coupon) {
        couponService.update(id, coupon);
        return Result.ok();
    }

    @Operation(summary = "上架/下架")
    @PutMapping("/{id}/status/{status}")
    public Result<Void> status(@PathVariable Long id, @PathVariable Integer status) {
        couponService.updateStatus(id, status);
        return Result.ok();
    }

    @Operation(summary = "删除（有领取记录则改为停用）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        couponService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "领取/使用记录（含用户手机、订单号）")
    @GetMapping("/{id}/records")
    public Result<PageResult<UserCoupon>> records(@PathVariable Long id, PageQuery query) {
        return Result.ok(couponService.records(id, query));
    }
}
