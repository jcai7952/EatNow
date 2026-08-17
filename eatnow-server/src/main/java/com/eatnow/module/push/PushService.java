package com.eatnow.module.push;

import com.eatnow.common.enums.OrderStatus;
import com.eatnow.module.order.entity.Orders;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigInteger;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 订单事件推送：
 * {type:'ORDER', event:'NEW'|'STATUS', orderId, orderNo, shopId, status, statusLabel, orderType, pickupCode, tableNo, totalAmount, ts}
 * 管理端按门店（SUPER 全部），顾客按 userId；每 30 秒 {type:'PING'} 心跳。所有异常吞掉，不影响业务。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PushService {

    public static final String EVENT_NEW = "NEW";
    public static final String EVENT_STATUS = "STATUS";

    private final WsSessionRegistry registry;
    private final ObjectMapper objectMapper;

    /** 同时推送给管理端与顾客 */
    public void orderEvent(Orders order, String event) {
        orderEvent(order, event, true, true);
    }

    public void orderEvent(Orders order, String event, boolean toAdmins, boolean toUser) {
        if (order == null) return;
        try {
            String json = objectMapper.writeValueAsString(build(order, event));
            if (toAdmins) registry.sendToAdmins(order.getShopId(), json);
            if (toUser) registry.sendToUser(order.getUserId(), json);
        } catch (Exception e) {
            log.warn("[WS] 推送订单事件失败 {} {}: {}", event, order.getOrderNo(), e.getMessage());
        }
    }

    private Map<String, Object> build(Orders o, String event) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", "ORDER");
        m.put("event", event);
        m.put("orderId", o.getId());
        m.put("orderNo", o.getOrderNo());
        m.put("shopId", o.getShopId());
        m.put("status", o.getStatus());
        m.put("statusLabel", OrderStatus.labelOf(o.getStatus(), o.getOrderType(), o.getDeliveryStatus()));
        m.put("orderType", o.getOrderType());
        m.put("deliveryStatus", o.getDeliveryStatus());
        m.put("pickupCode", o.getPickupCode());
        m.put("tableNo", o.getTableNo());
        m.put("totalAmount", o.getTotalAmount());
        // BigInteger 序列化为数字（全局 Long→String 仅针对 Long）
        m.put("ts", BigInteger.valueOf(System.currentTimeMillis()));
        return m;
    }

    @Scheduled(fixedRate = 30_000, initialDelay = 30_000)
    public void ping() {
        try {
            if (registry.adminCount() + registry.userCount() == 0) return;
            registry.broadcast("{\"type\":\"PING\",\"ts\":" + System.currentTimeMillis() + "}");
        } catch (Exception e) {
            log.debug("[WS] 心跳失败: {}", e.getMessage());
        }
    }
}
