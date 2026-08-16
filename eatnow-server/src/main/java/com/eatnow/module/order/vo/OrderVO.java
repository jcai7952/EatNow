package com.eatnow.module.order.vo;

import com.eatnow.module.order.entity.OrderDetail;
import com.eatnow.module.order.entity.Orders;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

/** 订单视图：订单 + 明细 + 展示文案 */
@Data
@EqualsAndHashCode(callSuper = true)
public class OrderVO extends Orders {
    private List<OrderDetail> details;
    /** 状态文案（状态 4 按类型区分：已上菜/配送中/待取餐） */
    private String statusLabel;
    private String orderTypeLabel;
    /** 待支付订单的支付截止时间 */
    private LocalDateTime payDeadline;
    /** 顾客昵称（管理端展示） */
    private String userNickname;
}
