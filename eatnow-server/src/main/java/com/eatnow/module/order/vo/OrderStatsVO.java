package com.eatnow.module.order.vo;

import lombok.Data;

/** 订单看板统计 */
@Data
public class OrderStatsVO {
    private long toBeAccepted;
    private long inProgress;
    private long ready;
    private long todayCount;
    private long pendingPayment;
}
