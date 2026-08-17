package com.eatnow.module.order.controller;

import cn.hutool.core.util.StrUtil;
import com.eatnow.common.LoginHelper;
import com.eatnow.common.PageQuery;
import com.eatnow.common.PageResult;
import com.eatnow.common.Result;
import com.eatnow.module.order.dto.OrderSubmitDTO;
import com.eatnow.module.order.service.OrderService;
import com.eatnow.module.order.vo.OrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Tag(name = "顾客端-订单")
@RestController
@RequestMapping("/api/app/order")
@RequiredArgsConstructor
public class AppOrderController {

    private final OrderService orderService;

    public record PayReq(String payMethod) {}
    public record CancelReq(String reason) {}

    @Operation(summary = "提交订单 → {orderId, orderNo, amount, couponAmount, pointsAmount, totalAmount, payDeadline}")
    @PostMapping("/submit")
    public Result<Map<String, Object>> submit(@Valid @RequestBody OrderSubmitDTO dto) {
        return Result.ok(orderService.submit(LoginHelper.userId(), dto));
    }

    @Operation(summary = "支付：mock → {provider, paid, orderId, payStatus, status, pickupCode}；wechat → {provider, timeStamp, nonceStr, package, signType, paySign}")
    @PostMapping("/{id}/pay")
    public Result<Map<String, Object>> pay(@PathVariable Long id, @RequestBody(required = false) PayReq req) {
        return Result.ok(orderService.pay(LoginHelper.userId(), id, req == null ? null : req.payMethod()));
    }

    @Operation(summary = "取消订单（待支付/待接单）")
    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id, @RequestBody(required = false) CancelReq req) {
        orderService.cancelByUser(LoginHelper.userId(), id, req == null ? null : req.reason());
        return Result.ok();
    }

    @Operation(summary = "确认完成（已出餐 → 已完成）")
    @PostMapping("/{id}/confirm")
    public Result<Void> confirm(@PathVariable Long id) {
        orderService.confirmByUser(LoginHelper.userId(), id);
        return Result.ok();
    }

    @Operation(summary = "我的订单分页（statuses 逗号分隔，如 2,3,4）")
    @GetMapping("/page")
    public Result<PageResult<OrderVO>> page(PageQuery query, @RequestParam(required = false) String statuses) {
        List<Integer> statusList = StrUtil.isBlank(statuses) ? null
                : Arrays.stream(statuses.split(",")).map(String::trim).filter(StrUtil::isNotBlank).map(Integer::valueOf).toList();
        return Result.ok(orderService.pageForUser(LoginHelper.userId(), statusList, query));
    }

    @Operation(summary = "订单详情")
    @GetMapping("/{id}")
    public Result<OrderVO> detail(@PathVariable Long id) {
        return Result.ok(orderService.detailForUser(LoginHelper.userId(), id));
    }
}
