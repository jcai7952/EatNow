package com.eatnow.module.order.payment;

import com.eatnow.module.order.entity.Orders;

/**
 * 支付适配层。当前实现为 MockPaymentService（模拟支付）；
 * 接入微信支付时新增 WxPaymentService（JSAPI 下单 / 回调 / 退款）并替换 Bean 即可，订单主流程无需改动。
 */
public interface PaymentService {

    /** 发起支付，返回支付流水号；同步返回视为支付成功（模拟支付） */
    PayResult pay(Orders order, String payMethod);

    /** 退款（取消已支付订单时调用） */
    void refund(Orders order, String reason);

    /** 支付方式标识：mock / wechat */
    String method();
}
