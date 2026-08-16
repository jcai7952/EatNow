package com.eatnow.module.menu.vo;

import com.eatnow.module.menu.entity.FlavorItem;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 顾客端菜单：分类 + 项目（菜品或套餐） */
@Data
public class MenuCategoryVO {
    private Long id;
    private String name;
    /** 1菜品分类 2套餐分类 */
    private Integer type;
    private List<MenuItemVO> items;

    @Data
    public static class MenuItemVO {
        private Long id;
        /** dish / setmeal */
        private String kind;
        private String name;
        private BigDecimal price;
        private String image;
        private String description;
        /** NULL=不限 */
        private Integer stock;
        private Integer sales;
        private Integer isRecommend;
        private List<FlavorItem> flavors;
        private List<SetmealDishVO> setmealDishes;
    }

    @Data
    public static class SetmealDishVO {
        private String name;
        private Integer copies;
    }
}
