package com.eatnow.module.table.controller;

import com.eatnow.common.Result;
import com.eatnow.module.table.entity.DiningTable;
import com.eatnow.module.table.service.DiningTableService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "顾客端-桌台")
@RestController
@RequestMapping("/api/app/table")
@RequiredArgsConstructor
public class AppTableController {

    private final DiningTableService tableService;

    @Operation(summary = "桌台信息（扫码后校验，公开）")
    @GetMapping("/{id}")
    public Result<Map<String, Object>> get(@PathVariable Long id) {
        DiningTable t = tableService.requireById(id);
        return Result.ok(Map.of("id", t.getId(), "tableNo", t.getTableNo(),
                "area", t.getArea() == null ? "" : t.getArea(), "seats", t.getSeats(), "status", t.getStatus()));
    }

    @Operation(summary = "按桌号查询（H5 输入桌号入口）")
    @GetMapping("/by-no/{tableNo}")
    public Result<Map<String, Object>> getByNo(@PathVariable String tableNo) {
        DiningTable t = tableService.lambdaQuery().eq(DiningTable::getTableNo, tableNo.trim().toUpperCase()).one();
        if (t == null) {
            t = tableService.lambdaQuery().eq(DiningTable::getTableNo, tableNo.trim()).one();
        }
        if (t == null) {
            return Result.fail("桌号不存在，请核对后重试");
        }
        return Result.ok(Map.of("id", t.getId(), "tableNo", t.getTableNo(),
                "area", t.getArea() == null ? "" : t.getArea(), "seats", t.getSeats(), "status", t.getStatus()));
    }
}
