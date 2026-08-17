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

/** 套餐 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("setmeal")
public class Setmeal extends BaseEntity {

    private Long shopId;

    @NotNull(message = "请选择分类")
    private Long categoryId;

    @NotBlank(message = "套餐名称不能为空")
    private String name;

    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0", message = "价格不能为负数")
    private BigDecimal price;

    private String image;
    private String description;
    /** 1起售 0停售 */
    private Integer status;
    private Integer sales;
    private Integer sort;

    /** 套餐包含的菜品 */
    @TableField(exist = false)
    private List<SetmealDish> dishes;

    @TableField(exist = false)
    private String categoryName;
}
