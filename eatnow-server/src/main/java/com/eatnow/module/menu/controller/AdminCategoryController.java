package com.eatnow.module.menu.controller;

import com.eatnow.common.Result;
import com.eatnow.module.menu.entity.Category;
import com.eatnow.module.menu.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "管理端-分类")
@RestController
@RequestMapping("/api/admin/category")
@RequiredArgsConstructor
public class AdminCategoryController {

    private final CategoryService categoryService;

    @Operation(summary = "分类列表（type：1菜品 2套餐，不传返回全部）")
    @GetMapping("/list")
    public Result<List<Category>> list(@RequestParam(required = false) Integer type,
                                       @RequestParam(required = false) Integer status) {
        return Result.ok(categoryService.list(type, status));
    }

    @Operation(summary = "新增分类")
    @PostMapping
    public Result<Category> create(@Valid @RequestBody Category category) {
        return Result.ok(categoryService.create(category));
    }

    @Operation(summary = "编辑分类")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody Category category) {
        categoryService.update(id, category);
        return Result.ok();
    }

    @Operation(summary = "启用/禁用")
    @PutMapping("/{id}/status/{status}")
    public Result<Void> status(@PathVariable Long id, @PathVariable Integer status) {
        categoryService.updateStatus(id, status);
        return Result.ok();
    }

    @Operation(summary = "删除分类（分类下无菜品/套餐时）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return Result.ok();
    }
}
