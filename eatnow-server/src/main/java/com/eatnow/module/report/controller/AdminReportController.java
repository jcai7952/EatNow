package com.eatnow.module.report.controller;

import com.eatnow.common.Result;
import com.eatnow.module.report.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Tag(name = "管理端-统计")
@RestController
@RequestMapping("/api/admin/report")
@RequiredArgsConstructor
public class AdminReportController {

    private final ReportService reportService;

    @Operation(summary = "工作台数据（今日概览 + 近7日营业额 + 类型占比 + TOP5 + 状态数）")
    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        return Result.ok(reportService.dashboard());
    }

    @Operation(summary = "区间概览")
    @GetMapping("/overview")
    public Result<Map<String, Object>> overview(@RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate begin,
                                                @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate end) {
        return Result.ok(reportService.overview(begin, end));
    }

    @Operation(summary = "营业额趋势（按天）")
    @GetMapping("/turnover")
    public Result<List<Map<String, Object>>> turnover(@RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate begin,
                                                      @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate end) {
        return Result.ok(reportService.turnover(begin, end));
    }

    @Operation(summary = "订单类型占比")
    @GetMapping("/order-type")
    public Result<List<Map<String, Object>>> orderType(@RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate begin,
                                                       @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate end) {
        return Result.ok(reportService.orderTypes(begin, end));
    }

    @Operation(summary = "菜品销量 TOP")
    @GetMapping("/top-dish")
    public Result<List<Map<String, Object>>> topDish(@RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate begin,
                                                     @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate end,
                                                     @RequestParam(defaultValue = "10") int limit) {
        return Result.ok(reportService.topDishes(begin, end, limit));
    }
}
