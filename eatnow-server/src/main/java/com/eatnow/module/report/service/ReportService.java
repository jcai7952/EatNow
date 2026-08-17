package com.eatnow.module.report.service;

import com.eatnow.common.ShopContext;
import com.eatnow.common.enums.OrderStatus;
import com.eatnow.common.enums.OrderType;
import com.eatnow.module.report.mapper.ReportMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final ReportMapper reportMapper;

    /** 工作台一次取数：今日概览 + 近 7 日营业额 + 订单类型占比 + TOP5 + 各状态数 */
    public Map<String, Object> dashboard() {
        LocalDate today = LocalDate.now();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("today", overview(today, today));
        result.put("turnover", turnover(today.minusDays(6), today));
        result.put("orderTypes", orderTypes(today.minusDays(6), today));
        result.put("topDishes", topDishes(today.minusDays(6), today, 5));
        result.put("statusCounts", statusCounts());
        return result;
    }

    public Map<String, Object> overview(LocalDate begin, LocalDate end) {
        LocalDateTime b = begin.atStartOfDay();
        LocalDateTime e = end.plusDays(1).atStartOfDay();
        Map<String, Object> raw = reportMapper.overview(ShopContext.get(), b, e);
        Map<String, Object> vo = new LinkedHashMap<>();
        BigDecimal turnover = toDecimal(raw.get("turnover"));
        long orderCount = toLong(raw.get("orderCount"));
        long validCount = toLong(raw.get("validOrderCount"));
        long paidCount = toLong(raw.get("paidCount"));
        vo.put("turnover", turnover);
        vo.put("orderCount", (int) orderCount);
        vo.put("validOrderCount", (int) validCount);
        vo.put("cancelledCount", (int) toLong(raw.get("cancelledCount")));
        vo.put("newUsers", (int) toLong(reportMapper.newUsers(b, e)));
        vo.put("avgTicket", paidCount == 0 ? BigDecimal.ZERO : turnover.divide(BigDecimal.valueOf(paidCount), 2, RoundingMode.HALF_UP));
        vo.put("completionRate", orderCount == 0 ? 0 : BigDecimal.valueOf(validCount * 100.0 / orderCount).setScale(1, RoundingMode.HALF_UP).doubleValue());
        return vo;
    }

    /** 按天营业额，补齐无数据的日期 */
    public List<Map<String, Object>> turnover(LocalDate begin, LocalDate end) {
        List<Map<String, Object>> rows = reportMapper.turnoverByDay(ShopContext.get(), begin.atStartOfDay(), end.plusDays(1).atStartOfDay());
        Map<String, Map<String, Object>> byDay = new HashMap<>();
        for (Map<String, Object> r : rows) {
            byDay.put(String.valueOf(r.get("day")), r);
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (LocalDate d = begin; !d.isAfter(end); d = d.plusDays(1)) {
            Map<String, Object> r = byDay.get(d.toString());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", d.toString());
            item.put("turnover", r == null ? BigDecimal.ZERO : toDecimal(r.get("turnover")));
            item.put("orderCount", r == null ? 0 : (int) toLong(r.get("orderCount")));
            result.add(item);
        }
        return result;
    }

    public List<Map<String, Object>> orderTypes(LocalDate begin, LocalDate end) {
        List<Map<String, Object>> rows = reportMapper.orderTypeStats(ShopContext.get(), begin.atStartOfDay(), end.plusDays(1).atStartOfDay());
        Map<Integer, Map<String, Object>> byType = new HashMap<>();
        for (Map<String, Object> r : rows) {
            byType.put((int) toLong(r.get("orderType")), r);
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (OrderType t : OrderType.values()) {
            Map<String, Object> r = byType.get(t.getCode());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("orderType", t.getCode());
            item.put("label", t.getLabel());
            item.put("orderCount", r == null ? 0 : (int) toLong(r.get("orderCount")));
            item.put("turnover", r == null ? BigDecimal.ZERO : toDecimal(r.get("turnover")));
            result.add(item);
        }
        return result;
    }

    public List<Map<String, Object>> topDishes(LocalDate begin, LocalDate end, int limit) {
        List<Map<String, Object>> rows = reportMapper.topDishes(ShopContext.get(), begin.atStartOfDay(), end.plusDays(1).atStartOfDay(), Math.max(1, Math.min(limit, 50)));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", r.get("name"));
            item.put("number", (int) toLong(r.get("number")));
            item.put("amount", toDecimal(r.get("amount")));
            result.add(item);
        }
        return result;
    }

    public List<Map<String, Object>> statusCounts() {
        Map<Integer, Long> counts = new HashMap<>();
        for (Map<String, Object> r : reportMapper.statusCounts(ShopContext.get())) {
            counts.put((int) toLong(r.get("status")), toLong(r.get("cnt")));
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (OrderStatus s : OrderStatus.values()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("status", s.getCode());
            item.put("label", s.getLabel());
            item.put("count", counts.getOrDefault(s.getCode(), 0L).intValue());
            result.add(item);
        }
        return result;
    }

    private static long toLong(Object v) {
        if (v == null) return 0L;
        if (v instanceof Number n) return n.longValue();
        return Long.parseLong(v.toString());
    }

    private static BigDecimal toDecimal(Object v) {
        if (v == null) return BigDecimal.ZERO;
        if (v instanceof BigDecimal b) return b.setScale(2, RoundingMode.HALF_UP);
        return new BigDecimal(v.toString()).setScale(2, RoundingMode.HALF_UP);
    }
}
