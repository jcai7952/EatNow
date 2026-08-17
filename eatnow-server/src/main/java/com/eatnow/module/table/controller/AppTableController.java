package com.eatnow.module.table.controller;

import com.eatnow.common.Result;
import com.eatnow.module.table.entity.DiningTable;
import com.eatnow.module.table.service.DiningTableService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@Tag(name = "顾客端-桌台")
@RestController
@RequestMapping("/api/app/table")
@RequiredArgsConstructor
public class AppTableController {

    private final DiningTableService tableService;

    @Operation(summary = "桌台信息（扫码后校验，公开）→ {id, shopId, tableNo, area, seats, status}")
    @GetMapping("/{id}")
    public Result<Map<String, Object>> get(@PathVariable Long id) {
        return Result.ok(toMap(tableService.requireById(id)));
    }

    @Operation(summary = "按桌号查询（当前门店；H5 输入桌号入口）")
    @GetMapping("/by-no/{tableNo}")
    public Result<Map<String, Object>> getByNo(@PathVariable String tableNo) {
        DiningTable t = tableService.getByNoInShop(tableNo);
        if (t == null) {
            return Result.fail("桌号不存在，请核对后重试");
        }
        return Result.ok(toMap(t));
    }

    private static Map<String, Object> toMap(DiningTable t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("shopId", t.getShopId());
        m.put("tableNo", t.getTableNo());
        m.put("area", t.getArea() == null ? "" : t.getArea());
        m.put("seats", t.getSeats());
        m.put("status", t.getStatus());
        return m;
    }
}
