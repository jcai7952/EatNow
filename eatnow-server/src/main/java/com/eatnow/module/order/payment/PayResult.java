package com.eatnow.module.order.payment;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 支付结果 */
@Data
@AllArgsConstructor
public class PayResult {
    /** 是否已支付成功（模拟支付同步成功；真实支付通常为 false，等待回调） */
    private boolean paid;
    /** 支付流水号 */
    private String payNo;
    /** 支付方式 */
    private String payMethod;
}
