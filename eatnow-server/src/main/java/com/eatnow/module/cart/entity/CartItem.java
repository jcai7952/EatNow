package com.eatnow.module.cart.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.eatnow.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 服务端购物车项（按 用户 + 门店；名称/图片/价格为加入时快照） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("cart_item")
public class CartItem extends BaseEntity {

    private Long userId;
    private Long shopId;
    private Long dishId;
    private Long setmealId;
    private String name;
    private String image;
    private BigDecimal price;
    private String flavor;
    private Integer number;
}
