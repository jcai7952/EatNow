package com.eatnow.common.enums;

/** 外卖配送状态 */
public final class DeliveryStatus {
    /** 待派单 */
    public static final int UNASSIGNED = 0;
    /** 待取餐（已有骑手） */
    public static final int ASSIGNED = 1;
    /** 配送中 */
    public static final int DELIVERING = 2;
    /** 已送达 */
    public static final int DELIVERED = 3;

    private DeliveryStatus() {
    }

    public static String labelOf(Integer code) {
        if (code == null) return "";
        return switch (code) {
            case UNASSIGNED -> "待派单";
            case ASSIGNED -> "待取餐";
            case DELIVERING -> "配送中";
            case DELIVERED -> "已送达";
            default -> "";
        };
    }
}
