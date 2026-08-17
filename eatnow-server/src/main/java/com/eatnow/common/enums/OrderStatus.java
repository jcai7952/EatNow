package com.eatnow.common.enums;

import lombok.Getter;

/**
 * 订单状态：
 * 1 待支付 → 2 待接单(已支付) → 3 制作中(已接单) → 4 已出餐(堂食已上菜/自取待取餐/外卖待骑手取餐→配送中) → 5 已完成
 * 任意非终态 → 6 已取消（已支付则同时退款）
 */
@Getter
public enum OrderStatus {
    PENDING_PAYMENT(1, "待支付"),
    TO_BE_ACCEPTED(2, "待接单"),
    ACCEPTED(3, "制作中"),
    READY(4, "已出餐"),
    COMPLETED(5, "已完成"),
    CANCELLED(6, "已取消");

    private final int code;
    private final String label;

    OrderStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(Integer code) {
        if (code != null) {
            for (OrderStatus s : values()) {
                if (s.code == code) {
                    return s.label;
                }
            }
        }
        return "";
    }

    /** 状态 4 按订单类型展示不同文案 */
    public static String labelOf(Integer status, Integer orderType) {
        return labelOf(status, orderType, null);
    }

    /** 状态 4 按订单类型展示不同文案；外卖单再按配送状态区分（2 配送中 / 否则 待骑手取餐） */
    public static String labelOf(Integer status, Integer orderType, Integer deliveryStatus) {
        if (status != null && status == READY.code) {
            OrderType t = OrderType.of(orderType);
            if (t == OrderType.DINE_IN) return "已上菜";
            if (t == OrderType.DELIVERY) {
                return DeliveryStatus.DELIVERING == (deliveryStatus == null ? -1 : deliveryStatus) ? "配送中" : "待骑手取餐";
            }
            if (t == OrderType.PICKUP) return "待取餐";
        }
        return labelOf(status);
    }
}
