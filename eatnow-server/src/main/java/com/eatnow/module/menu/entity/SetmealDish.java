package com.eatnow.module.menu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/** 套餐-菜品关系（名称/价格为快照） */
@Data
@TableName("setmeal_dish")
public class SetmealDish implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long setmealId;
    private Long dishId;
    private String name;
    private BigDecimal price;
    private Integer copies;
}
