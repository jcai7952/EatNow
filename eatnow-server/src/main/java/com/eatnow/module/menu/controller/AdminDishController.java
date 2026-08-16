package com.eatnow.module.menu.controller;

import com.eatnow.common.PageQuery;
import com.eatnow.common.PageResult;
import com.eatnow.common.Result;
import com.eatnow.module.menu.entity.Dish;
import com.eatnow.module.menu.service.DishService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "管理端-菜品")
@RestController
@RequestMapping("/api/admin/dish")
@RequiredArgsConstructor
public class AdminDishController {

    private final DishService dishService;

    @Operation(summary = "菜品分页")
    @GetMapping("/page")
    public Result<PageResult<Dish>> page(PageQuery query,
                                         @RequestParam(required = false) String name,
                                         @RequestParam(required = false) Long categoryId,
                                         @RequestParam(required = false) Integer status) {
        return Result.ok(dishService.page(query, name, categoryId, status));
    }

    @Operation(summary = "菜品列表（套餐选菜用）")
    @GetMapping("/list")
    public Result<List<Dish>> list(@RequestParam(required = false) Long categoryId,
                                   @RequestParam(required = false) Integer status) {
        return Result.ok(dishService.listByCategory(categoryId, status));
    }

    @Operation(summary = "菜品详情")
    @GetMapping("/{id}")
    public Result<Dish> detail(@PathVariable Long id) {
        return Result.ok(dishService.detail(id));
    }

    @Operation(summary = "新增菜品（含 flavors）")
    @PostMapping
    public Result<Dish> create(@Valid @RequestBody Dish dish) {
        return Result.ok(dishService.create(dish));
    }

    @Operation(summary = "编辑菜品")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody Dish dish) {
        dishService.update(id, dish);
        return Result.ok();
    }

    @Operation(summary = "起售/停售")
    @PutMapping("/{id}/status/{status}")
    public Result<Void> status(@PathVariable Long id, @PathVariable Integer status) {
        dishService.updateStatus(id, status);
        return Result.ok();
    }

    @Operation(summary = "删除菜品（需已停售且未被套餐引用）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        dishService.delete(id);
        return Result.ok();
    }
}
