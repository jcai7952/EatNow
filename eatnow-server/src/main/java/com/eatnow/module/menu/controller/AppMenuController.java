package com.eatnow.module.menu.controller;

import com.eatnow.common.Result;
import com.eatnow.module.menu.service.MenuService;
import com.eatnow.module.menu.vo.MenuCategoryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "顾客端-菜单")
@RestController
@RequestMapping("/api/app/menu")
@RequiredArgsConstructor
public class AppMenuController {

    private final MenuService menuService;

    @Operation(summary = "完整菜单：启用分类 + 在售菜品/套餐（公开）")
    @GetMapping
    public Result<List<MenuCategoryVO>> menu() {
        return Result.ok(menuService.getMenu());
    }
}
