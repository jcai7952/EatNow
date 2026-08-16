package com.eatnow.module.order.payment;

import com.eatnow.module.order.entity.Orders;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/** 模拟支付：同步成功，流水号 = "MOCK" + 订单号 */
@Slf4j
@Service
public class MockPaymentService implements PaymentService {

    public static final String METHOD = "mock";

    @Override
    public PayResult pay(Orders order, String payMethod) {
        String payNo = "MOCK" + order.getOrderNo();
        log.info("[PAY-MOCK] 订单 {} 金额 {} 模拟支付成功，流水号 {}", order.getOrderNo(), order.getTotalAmount(), payNo);
        return new PayResult(true, payNo, METHOD);
    }

    @Override
    public void refund(Orders order, String reason) {
        log.info("[REFUND-MOCK] 订单 {} 金额 {} 模拟退款成功，原因：{}", order.getOrderNo(), order.getTotalAmount(), reason);
    }

    @Override
    public String method() {
        return METHOD;
    }
}
