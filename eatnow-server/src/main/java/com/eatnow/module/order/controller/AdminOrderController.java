package com.eatnow.module.order.controller;

import com.eatnow.common.PageResult;
import com.eatnow.common.Result;
import com.eatnow.module.order.dto.OrderPageQuery;
import com.eatnow.module.order.service.OrderService;
import com.eatnow.module.order.vo.OrderStatsVO;
import com.eatnow.module.order.vo.OrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "管理端-订单")
@RestController
@RequestMapping("/api/admin/order")
@RequiredArgsConstructor
public class AdminOrderController {

    private final OrderService orderService;

    public record ReasonReq(String reason) {}

    @Operation(summary = "订单分页")
    @GetMapping("/page")
    public Result<PageResult<OrderVO>> page(OrderPageQuery query) {
        return Result.ok(orderService.pageForAdmin(query));
    }

    @Operation(summary = "订单详情")
    @GetMapping("/{id}")
    public Result<OrderVO> detail(@PathVariable Long id) {
        return Result.ok(orderService.detail(id));
    }

    @Operation(summary = "看板统计（待接单/制作中/已出餐/今日单数）")
    @GetMapping("/stats")
    public Result<OrderStatsVO> stats() {
        return Result.ok(orderService.stats());
    }

    @Operation(summary = "后厨看板：待接单 + 制作中")
    @GetMapping("/kitchen")
    public Result<List<OrderVO>> kitchen() {
        return Result.ok(orderService.kitchen());
    }

    @Operation(summary = "接单")
    @PostMapping("/{id}/accept")
    public Result<Void> accept(@PathVariable Long id) {
        orderService.accept(id);
        return Result.ok();
    }

    @Operation(summary = "拒单（退款）")
    @PostMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id, @RequestBody(required = false) ReasonReq req) {
        orderService.reject(id, req == null ? null : req.reason());
        return Result.ok();
    }

    @Operation(summary = "出餐 / 开始配送")
    @PostMapping("/{id}/ready")
    public Result<Void> ready(@PathVariable Long id) {
        orderService.ready(id);
        return Result.ok();
    }

    @Operation(summary = "完成")
    @PostMapping("/{id}/complete")
    public Result<Void> complete(@PathVariable Long id) {
        orderService.complete(id);
        return Result.ok();
    }

    @Operation(summary = "取消（已支付则退款）")
    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id, @RequestBody(required = false) ReasonReq req) {
        orderService.cancelByAdmin(id, req == null ? null : req.reason());
        return Result.ok();
    }
}
