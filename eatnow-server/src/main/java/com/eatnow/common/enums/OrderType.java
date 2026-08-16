package com.eatnow.common.enums;

import lombok.Getter;

/** 订单类型 */
@Getter
public enum OrderType {
    DINE_IN(1, "堂食"),
    DELIVERY(2, "外卖"),
    PICKUP(3, "自取");

    private final int code;
    private final String label;

    OrderType(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public static OrderType of(Integer code) {
        if (code != null) {
            for (OrderType t : values()) {
                if (t.code == code) {
                    return t;
                }
            }
        }
        return null;
    }

    public static String labelOf(Integer code) {
        OrderType t = of(code);
        return t == null ? "" : t.label;
    }
}
