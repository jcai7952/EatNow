package com.eatnow.module.coupon.controller;

import com.eatnow.common.LoginHelper;
import com.eatnow.common.PageQuery;
import com.eatnow.common.PageResult;
import com.eatnow.common.Result;
import com.eatnow.module.coupon.entity.PointsLog;
import com.eatnow.module.coupon.service.PointsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "顾客端-积分")
@RestController
@RequestMapping("/api/app/points")
@RequiredArgsConstructor
public class AppPointsController {

    private final PointsService pointsService;

    @Operation(summary = "积分流水分页")
    @GetMapping("/log")
    public Result<PageResult<PointsLog>> log(PageQuery query) {
        return Result.ok(pointsService.log(LoginHelper.userId(), query));
    }

    @Operation(summary = "积分规则 → {earnRate, deductPerYuan, maxDeductRatio, reviewRewardPoints}")
    @GetMapping("/rule")
    public Result<Map<String, Object>> rule() {
        return Result.ok(pointsService.rule());
    }
}
