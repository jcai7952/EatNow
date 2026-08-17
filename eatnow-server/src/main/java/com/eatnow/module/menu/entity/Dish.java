package com.eatnow.module.menu.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.eatnow.common.BaseEntity;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.List;

/** 菜品（口味以 JSON 列存储） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "dish", autoResultMap = true)
public class Dish extends BaseEntity {

    private Long shopId;

    @NotNull(message = "请选择分类")
    private Long categoryId;

    @NotBlank(message = "菜品名称不能为空")
    private String name;

    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0", message = "价格不能为负数")
    private BigDecimal price;

    private String image;
    private String description;
    /** 1起售 0停售 */
    private Integer status;
    /** 库存，NULL=不限 */
    private Integer stock;
    private Integer sales;
    private Integer isRecommend;
    private Integer sort;

    @TableField(typeHandler = FlavorListTypeHandler.class)
    private List<FlavorItem> flavors;

    /** 分类名（列表展示） */
    @TableField(exist = false)
    private String categoryName;
}
