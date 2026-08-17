package com.eatnow.module.print.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.eatnow.common.PageQuery;
import com.eatnow.common.PageResult;
import com.eatnow.common.Result;
import com.eatnow.common.ShopContext;
import com.eatnow.module.order.entity.Orders;
import com.eatnow.module.order.mapper.OrdersMapper;
import com.eatnow.module.print.entity.PrintJob;
import com.eatnow.module.print.mapper.PrintJobMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Tag(name = "管理端-打印记录")
@RestController
@RequestMapping("/api/admin/print")
@RequiredArgsConstructor
public class AdminPrintController {

    private final PrintJobMapper printJobMapper;
    private final OrdersMapper ordersMapper;

    @Operation(summary = "打印记录分页（当前门店）")
    @GetMapping("/page")
    public Result<PageResult<PrintJob>> page(PageQuery query, @RequestParam(required = false) Integer status) {
        Page<PrintJob> page = printJobMapper.selectPage(query.toPage(), new LambdaQueryWrapper<PrintJob>()
                .eq(PrintJob::getShopId, ShopContext.get())
                .eq(status != null, PrintJob::getStatus, status)
                .orderByDesc(PrintJob::getCreateTime));
        List<Long> orderIds = page.getRecords().stream().map(PrintJob::getOrderId).filter(java.util.Objects::nonNull).distinct().toList();
        if (!orderIds.isEmpty()) {
            Map<Long, String> orderNos = ordersMapper.selectBatchIds(orderIds).stream()
                    .collect(Collectors.toMap(Orders::getId, Orders::getOrderNo, (a, b) -> a));
            page.getRecords().forEach(j -> j.setOrderNo(orderNos.get(j.getOrderId())));
        }
        return Result.ok(PageResult.of(page));
    }
}
