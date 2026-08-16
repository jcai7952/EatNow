package com.eatnow.module.order.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 每分钟扫描一次：超过 app.order.pay-timeout-minutes 仍未支付的订单自动取消并回补库存 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderTimeoutTask {

    private final OrderService orderService;

    @Scheduled(fixedDelay = 60_000, initialDelay = 30_000)
    public void cancelTimeoutOrders() {
        try {
            int n = orderService.cancelTimeoutOrders();
            if (n > 0) {
                log.info("超时未支付订单自动取消 {} 笔", n);
            }
        } catch (Exception e) {
            log.error("超时订单扫描失败", e);
        }
    }
}
