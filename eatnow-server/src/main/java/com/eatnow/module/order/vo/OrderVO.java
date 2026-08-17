package com.eatnow.module.order.vo;

import com.eatnow.module.order.entity.OrderDetail;
import com.eatnow.module.order.entity.Orders;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

/** 订单视图：订单 + 明细 + 展示文案（deliveryStatus / riderName 等直接来自 Orders） */
@Data
@EqualsAndHashCode(callSuper = true)
public class OrderVO extends Orders {
    private List<OrderDetail> details;
    /** 状态文案（状态 4 按类型区分：已上菜/待取餐；外卖按配送状态：待骑手取餐/配送中） */
    private String statusLabel;
    private String orderTypeLabel;
    /** 配送状态文案 */
    private String deliveryStatusLabel;
    /** 待支付订单的支付截止时间 */
    private LocalDateTime payDeadline;
    /** 顾客昵称（管理端展示） */
    private String userNickname;
    /** 骑手电话 */
    private String riderPhone;
    /** 门店名 */
    private String shopName;
}
