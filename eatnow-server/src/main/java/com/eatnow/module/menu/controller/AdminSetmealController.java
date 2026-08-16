package com.eatnow.module.menu.controller;

import com.eatnow.common.PageQuery;
import com.eatnow.common.PageResult;
import com.eatnow.common.Result;
import com.eatnow.module.menu.entity.Setmeal;
import com.eatnow.module.menu.service.SetmealService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "管理端-套餐")
@RestController
@RequestMapping("/api/admin/setmeal")
@RequiredArgsConstructor
public class AdminSetmealController {

    private final SetmealService setmealService;

    @Operation(summary = "套餐分页")
    @GetMapping("/page")
    public Result<PageResult<Setmeal>> page(PageQuery query,
                                            @RequestParam(required = false) String name,
                                            @RequestParam(required = false) Long categoryId,
                                            @RequestParam(required = false) Integer status) {
        return Result.ok(setmealService.page(query, name, categoryId, status));
    }

    @Operation(summary = "套餐详情（含菜品）")
    @GetMapping("/{id}")
    public Result<Setmeal> detail(@PathVariable Long id) {
        return Result.ok(setmealService.detail(id));
    }

    @Operation(summary = "新增套餐（dishes: [{dishId, copies}]）")
    @PostMapping
    public Result<Setmeal> create(@Valid @RequestBody Setmeal setmeal) {
        return Result.ok(setmealService.create(setmeal));
    }

    @Operation(summary = "编辑套餐")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody Setmeal setmeal) {
        setmealService.update(id, setmeal);
        return Result.ok();
    }

    @Operation(summary = "起售/停售")
    @PutMapping("/{id}/status/{status}")
    public Result<Void> status(@PathVariable Long id, @PathVariable Integer status) {
        setmealService.updateStatus(id, status);
        return Result.ok();
    }

    @Operation(summary = "删除套餐（需已停售）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        setmealService.delete(id);
        return Result.ok();
    }
}
