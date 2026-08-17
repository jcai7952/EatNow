package com.eatnow.module.review.controller;

import com.eatnow.common.LoginHelper;
import com.eatnow.common.PageQuery;
import com.eatnow.common.PageResult;
import com.eatnow.common.Result;
import com.eatnow.module.review.dto.ReviewDTO;
import com.eatnow.module.review.entity.OrderReview;
import com.eatnow.module.review.service.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "顾客端-评价")
@RestController
@RequestMapping("/api/app/review")
@RequiredArgsConstructor
public class AppReviewController {

    private final ReviewService reviewService;

    @Operation(summary = "提交评价 {orderId, rating, content?, images?}（订单已完成、本人、未评价；奖励积分）")
    @PostMapping
    public Result<OrderReview> create(@Valid @RequestBody ReviewDTO dto) {
        return Result.ok(reviewService.create(LoginHelper.userId(), dto));
    }

    @Operation(summary = "我的某订单评价（未评价返回 null）")
    @GetMapping("/order/{orderId}")
    public Result<OrderReview> byOrder(@PathVariable Long orderId) {
        return Result.ok(reviewService.getByOrder(LoginHelper.userId(), orderId));
    }

    @Operation(summary = "门店评价列表（公开，当前门店，昵称脱敏）")
    @GetMapping("/list")
    public Result<PageResult<OrderReview>> list(PageQuery query) {
        return Result.ok(reviewService.listPublic(query));
    }
}
