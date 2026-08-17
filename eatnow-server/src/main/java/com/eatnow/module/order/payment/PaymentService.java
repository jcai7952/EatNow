package com.eatnow.module.order.payment;

import com.eatnow.module.order.entity.Orders;

import java.util.Map;

/**
 * 支付适配层：MockPaymentService（模拟，同步成功）/ WechatPaymentService（微信支付 V3 JSAPI），
 * 由 app.pay.provider 选择；订单主流程不感知具体渠道。
 */
public interface PaymentService {

    /** mock / wechat */
    String provider();

    /**
     * 预下单。
     * mock：返回 {paid:true, payNo}，订单流程直接置为已支付；
     * wechat：返回小程序拉起支付所需参数 {provider, timeStamp, nonceStr, package, signType, paySign}，等待回调。
     */
    Map<String, Object> prepay(Orders order, String openid);

    /** 退款（取消已支付订单时调用）；成功返回 paid=true 与退款单号 */
    PayResult refund(Orders order);
}
