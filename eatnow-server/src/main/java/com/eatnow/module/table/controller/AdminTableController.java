package com.eatnow.module.table.controller;

import com.eatnow.common.Result;
import com.eatnow.module.order.service.OrderService;
import com.eatnow.module.order.vo.OrderVO;
import com.eatnow.module.table.entity.DiningTable;
import com.eatnow.module.table.service.DiningTableService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "管理端-桌台")
@RestController
@RequestMapping("/api/admin/table")
@RequiredArgsConstructor
public class AdminTableController {

    private final DiningTableService tableService;
    private final OrderService orderService;

    @Operation(summary = "桌台列表（含进行中订单数）")
    @GetMapping("/list")
    public Result<List<DiningTable>> list() {
        return Result.ok(tableService.listAll());
    }

    @Operation(summary = "新增桌台")
    @PostMapping
    public Result<DiningTable> create(@Valid @RequestBody DiningTable table) {
        return Result.ok(tableService.create(table));
    }

    @Operation(summary = "编辑桌台")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody DiningTable table) {
        tableService.update(id, table);
        return Result.ok();
    }

    @Operation(summary = "修改状态（0空闲 1使用中 2待清理）")
    @PutMapping("/{id}/status/{status}")
    public Result<Void> status(@PathVariable Long id, @PathVariable Integer status) {
        tableService.updateStatus(id, status);
        return Result.ok();
    }

    @Operation(summary = "清台（无进行中订单时置为空闲）")
    @PostMapping("/{id}/clear")
    public Result<Void> clear(@PathVariable Long id) {
        tableService.clear(id);
        return Result.ok();
    }

    @Operation(summary = "当前账单：该桌今日堂食订单")
    @GetMapping("/{id}/orders")
    public Result<List<OrderVO>> orders(@PathVariable Long id) {
        tableService.requireInShop(id);
        return Result.ok(orderService.listByTable(id));
    }

    @Operation(summary = "删除桌台（无订单记录时）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        tableService.delete(id);
        return Result.ok();
    }
}
