package com.eatnow.module.order.payment;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 支付 / 退款结果 */
@Data
@AllArgsConstructor
public class PayResult {
    /** 是否已同步完成（模拟支付同步成功；真实支付通常为 false，等待回调） */
    private boolean paid;
    /** 支付流水号 / 退款单号 */
    private String payNo;
    /** 支付方式：mock / wechat */
    private String payMethod;
}
