package com.eatnow.module.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** 顾客提交订单 */
@Data
public class OrderSubmitDTO {

    @NotNull(message = "请选择用餐方式")
    private Integer orderType;
    /** 堂食必填 */
    private Long tableId;
    /** 外卖必填 */
    private Long addressId;
    /** 自取/外卖联系电话（不填取账号手机号） */
    private String phone;
    /** 预计送达/取餐时间，空=立即 */
    private LocalDateTime expectedTime;
    /** 餐具数量，-1 按餐量 */
    private Integer tablewareNumber;
    private String remark;

    /** 使用的用户优惠券 id（可选） */
    private Long userCouponId;
    /** 想使用的积分数（可选；服务端按规则封顶） */
    @Min(value = 0, message = "积分不能为负数")
    private Integer usePoints;

    @NotEmpty(message = "购物车为空")
    @Valid
    private List<OrderItemDTO> items;

    @Data
    public static class OrderItemDTO {
        private Long dishId;
        private Long setmealId;
        @NotNull(message = "数量不能为空")
        @Min(value = 1, message = "数量至少为 1")
        private Integer number;
        private String flavor;
    }
}
