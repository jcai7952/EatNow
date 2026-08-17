package com.eatnow.module.cart.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 购物车加入 / 同步项：dishId 与 setmealId 二选一 */
@Data
public class CartItemDTO {
    private Long dishId;
    private Long setmealId;
    private String flavor;
    /** 增量（add 时可为负数，合并后 ≤0 删除） */
    @NotNull(message = "数量不能为空")
    private Integer number;
}
