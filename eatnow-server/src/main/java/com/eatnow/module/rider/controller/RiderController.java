package com.eatnow.module.rider.controller;

import com.eatnow.common.LoginHelper;
import com.eatnow.common.PageQuery;
import com.eatnow.common.PageResult;
import com.eatnow.common.Result;
import com.eatnow.module.order.service.OrderService;
import com.eatnow.module.order.vo.OrderVO;
import com.eatnow.module.rider.entity.Rider;
import com.eatnow.module.rider.service.RiderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 骑手端（r_ 身份，路由鉴权见 SaTokenConfig） */
@Tag(name = "骑手端")
@RestController
@RequestMapping("/api/rider")
@RequiredArgsConstructor
public class RiderController {

    private final RiderService riderService;
    private final OrderService orderService;

    public record OnlineReq(@NotNull(message = "online 不能为空") Integer online) {}

    @Operation(summary = "我的资料")
    @GetMapping("/profile")
    public Result<Rider> profile() {
        return Result.ok(riderService.profile(LoginHelper.riderId()));
    }

    @Operation(summary = "上线/下线 {online: 1|0}")
    @PutMapping("/online")
    public Result<Void> online(@Validated @RequestBody OnlineReq req) {
        riderService.updateOnline(LoginHelper.riderId(), req.online());
        return Result.ok();
    }

    @Operation(summary = "统计 → {todayDelivered, todayAmount, doing}")
    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        return Result.ok(orderService.riderStats(LoginHelper.riderId()));
    }

    @Operation(summary = "订单列表 ?tab=pool|mine|done")
    @GetMapping("/orders")
    public Result<PageResult<OrderVO>> orders(@RequestParam(defaultValue = "pool") String tab, PageQuery query) {
        return Result.ok(orderService.riderOrders(LoginHelper.riderId(), tab, query));
    }

    @Operation(summary = "抢单（待派单 → 待取餐）")
    @PostMapping("/order/{id}/grab")
    public Result<Void> grab(@PathVariable Long id) {
        orderService.grab(LoginHelper.riderId(), id);
        return Result.ok();
    }

    @Operation(summary = "取餐（待取餐 → 配送中，须商家已出餐）")
    @PostMapping("/order/{id}/pickup")
    public Result<Void> pickup(@PathVariable Long id) {
        orderService.pickup(LoginHelper.riderId(), id);
        return Result.ok();
    }

    @Operation(summary = "送达（配送中 → 已送达，订单完成）")
    @PostMapping("/order/{id}/deliver")
    public Result<Void> deliver(@PathVariable Long id) {
        orderService.deliver(LoginHelper.riderId(), id);
        return Result.ok();
    }
}
