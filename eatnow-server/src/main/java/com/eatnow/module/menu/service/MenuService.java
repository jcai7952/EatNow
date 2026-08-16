package com.eatnow.module.menu.service;

import com.eatnow.module.menu.entity.Category;
import com.eatnow.module.menu.entity.Dish;
import com.eatnow.module.menu.entity.Setmeal;
import com.eatnow.module.menu.vo.MenuCategoryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 顾客端菜单组装：启用的分类 + 在售的菜品/套餐，一次返回 */
@Service
@RequiredArgsConstructor
public class MenuService {

    private final CategoryService categoryService;
    private final DishService dishService;
    private final SetmealService setmealService;

    public List<MenuCategoryVO> getMenu() {
        List<Category> categories = categoryService.list(null, 1);
        Map<Long, List<Dish>> dishes = dishService.listByCategory(null, 1).stream()
                .collect(Collectors.groupingBy(Dish::getCategoryId));
        Map<Long, List<Setmeal>> setmeals = setmealService.listOnSale().stream()
                .collect(Collectors.groupingBy(Setmeal::getCategoryId));

        List<MenuCategoryVO> result = new ArrayList<>();
        for (Category c : categories) {
            MenuCategoryVO vo = new MenuCategoryVO();
            vo.setId(c.getId());
            vo.setName(c.getName());
            vo.setType(c.getType());
            List<MenuCategoryVO.MenuItemVO> items = new ArrayList<>();
            if (Integer.valueOf(2).equals(c.getType())) {
                setmeals.getOrDefault(c.getId(), Collections.emptyList()).forEach(s -> items.add(toItem(s)));
            } else {
                dishes.getOrDefault(c.getId(), Collections.emptyList()).forEach(d -> items.add(toItem(d)));
            }
            if (items.isEmpty()) {
                continue; // 空分类不展示
            }
            vo.setItems(items);
            result.add(vo);
        }
        return result;
    }

    private MenuCategoryVO.MenuItemVO toItem(Dish d) {
        MenuCategoryVO.MenuItemVO item = new MenuCategoryVO.MenuItemVO();
        item.setId(d.getId());
        item.setKind("dish");
        item.setName(d.getName());
        item.setPrice(d.getPrice());
        item.setImage(d.getImage());
        item.setDescription(d.getDescription());
        item.setStock(d.getStock());
        item.setSales(d.getSales());
        item.setIsRecommend(d.getIsRecommend());
        item.setFlavors(d.getFlavors() == null ? Collections.emptyList() : d.getFlavors());
        item.setSetmealDishes(Collections.emptyList());
        return item;
    }

    private MenuCategoryVO.MenuItemVO toItem(Setmeal s) {
        MenuCategoryVO.MenuItemVO item = new MenuCategoryVO.MenuItemVO();
        item.setId(s.getId());
        item.setKind("setmeal");
        item.setName(s.getName());
        item.setPrice(s.getPrice());
        item.setImage(s.getImage());
        item.setDescription(s.getDescription());
        item.setStock(null);
        item.setSales(s.getSales());
        item.setIsRecommend(0);
        item.setFlavors(Collections.emptyList());
        item.setSetmealDishes(s.getDishes() == null ? Collections.emptyList() : s.getDishes().stream().map(sd -> {
            MenuCategoryVO.SetmealDishVO v = new MenuCategoryVO.SetmealDishVO();
            v.setName(sd.getName());
            v.setCopies(sd.getCopies());
            return v;
        }).collect(Collectors.toList()));
        return item;
    }
}
