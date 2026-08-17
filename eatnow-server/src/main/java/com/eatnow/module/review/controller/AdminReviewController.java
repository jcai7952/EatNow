package com.eatnow.module.review.controller;

import com.eatnow.common.PageQuery;
import com.eatnow.common.PageResult;
import com.eatnow.common.Result;
import com.eatnow.module.review.entity.OrderReview;
import com.eatnow.module.review.service.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Tag(name = "管理端-评价")
@RestController
@RequestMapping("/api/admin/review")
@RequiredArgsConstructor
public class AdminReviewController {

    private final ReviewService reviewService;

    public record ReplyReq(@NotBlank(message = "回复内容不能为空") String reply) {}

    @Operation(summary = "评价分页（当前门店）?rating")
    @GetMapping("/page")
    public Result<PageResult<OrderReview>> page(PageQuery query, @RequestParam(required = false) Integer rating) {
        return Result.ok(reviewService.adminPage(query, rating));
    }

    @Operation(summary = "商家回复 {reply}")
    @PostMapping("/{id}/reply")
    public Result<Void> reply(@PathVariable Long id, @Validated @RequestBody ReplyReq req) {
        reviewService.reply(id, req.reply());
        return Result.ok();
    }

    @Operation(summary = "显示/隐藏（1 显示 0 隐藏）")
    @PutMapping("/{id}/status/{status}")
    public Result<Void> status(@PathVariable Long id, @PathVariable Integer status) {
        reviewService.updateStatus(id, status);
        return Result.ok();
    }
}
