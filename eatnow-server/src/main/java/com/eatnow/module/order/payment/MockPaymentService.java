package com.eatnow.module.order.payment;

import com.eatnow.module.order.entity.Orders;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/** 模拟支付：同步成功，流水号 = "MOCK" + 订单号 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "app.pay", name = "provider", havingValue = "mock", matchIfMissing = true)
public class MockPaymentService implements PaymentService {

    public static final String PROVIDER = "mock";

    @Override
    public String provider() {
        return PROVIDER;
    }

    @Override
    public Map<String, Object> prepay(Orders order, String openid) {
        String payNo = "MOCK" + order.getOrderNo();
        log.info("[PAY-MOCK] 订单 {} 金额 {} 模拟支付成功，流水号 {}", order.getOrderNo(), order.getTotalAmount(), payNo);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("provider", PROVIDER);
        r.put("paid", true);
        r.put("payNo", payNo);
        return r;
    }

    @Override
    public PayResult refund(Orders order) {
        String refundNo = "REFUND" + order.getOrderNo();
        log.info("[REFUND-MOCK] 订单 {} 金额 {} 模拟退款成功，退款单号 {}", order.getOrderNo(), order.getTotalAmount(), refundNo);
        return new PayResult(true, refundNo, PROVIDER);
    }
}
