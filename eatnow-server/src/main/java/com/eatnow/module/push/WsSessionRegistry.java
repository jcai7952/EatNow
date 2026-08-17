package com.eatnow.module.push;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket 会话表（线程安全）：
 * - 管理端会话（attributes：loginId / role / shopId），SUPER 收全部门店，其余仅收本店
 * - 顾客会话按 userId 分组
 * 所有会话包一层 ConcurrentWebSocketSessionDecorator，避免并发发送异常。
 */
@Slf4j
@Component
public class WsSessionRegistry {

    public static final String ATTR_LOGIN_ID = "loginId";
    public static final String ATTR_ROLE = "role";
    public static final String ATTR_SHOP_ID = "shopId";
    public static final String ATTR_USER_ID = "userId";

    private static final int SEND_TIMEOUT_MS = 3000;
    private static final int BUFFER_LIMIT = 256 * 1024;

    private final Map<String, WebSocketSession> adminSessions = new ConcurrentHashMap<>();
    private final Map<Long, Set<WebSocketSession>> userSessions = new ConcurrentHashMap<>();
    private final Map<String, WebSocketSession> allUserSessions = new ConcurrentHashMap<>();

    public void addAdmin(WebSocketSession raw) {
        adminSessions.put(raw.getId(), decorate(raw));
        log.info("[WS] 管理端连接 {} loginId={} role={} shopId={}（在线 {}）", raw.getId(),
                raw.getAttributes().get(ATTR_LOGIN_ID), raw.getAttributes().get(ATTR_ROLE),
                raw.getAttributes().get(ATTR_SHOP_ID), adminSessions.size());
    }

    public void removeAdmin(WebSocketSession raw) {
        adminSessions.remove(raw.getId());
    }

    public void addUser(WebSocketSession raw) {
        Long userId = userIdOf(raw);
        if (userId == null) return;
        WebSocketSession s = decorate(raw);
        allUserSessions.put(raw.getId(), s);
        userSessions.computeIfAbsent(userId, k -> ConcurrentHashMap.newKeySet()).add(s);
        log.info("[WS] 顾客连接 {} userId={}", raw.getId(), userId);
    }

    public void removeUser(WebSocketSession raw) {
        WebSocketSession s = allUserSessions.remove(raw.getId());
        Long userId = userIdOf(raw);
        if (userId != null) {
            Set<WebSocketSession> set = userSessions.get(userId);
            if (set != null) {
                if (s != null) set.remove(s);
                set.removeIf(x -> Objects.equals(x.getId(), raw.getId()));
                if (set.isEmpty()) userSessions.remove(userId, set);
            }
        }
    }

    /** 推送给管理端：SUPER 全部；否则 shopId 匹配 */
    public void sendToAdmins(Long shopId, String json) {
        for (WebSocketSession s : adminSessions.values()) {
            Object role = s.getAttributes().get(ATTR_ROLE);
            Object sid = s.getAttributes().get(ATTR_SHOP_ID);
            boolean match = "SUPER".equals(role) || (sid != null && shopId != null && sid.toString().equals(shopId.toString()));
            if (match) send(s, json);
        }
    }

    public void sendToUser(Long userId, String json) {
        if (userId == null) return;
        Set<WebSocketSession> set = userSessions.get(userId);
        if (set == null) return;
        for (WebSocketSession s : set) send(s, json);
    }

    public void broadcast(String json) {
        adminSessions.values().forEach(s -> send(s, json));
        allUserSessions.values().forEach(s -> send(s, json));
    }

    public int adminCount() {
        return adminSessions.size();
    }

    public int userCount() {
        return allUserSessions.size();
    }

    private void send(WebSocketSession s, String json) {
        try {
            if (s.isOpen()) {
                s.sendMessage(new TextMessage(json));
            }
        } catch (Exception e) {
            log.debug("[WS] 发送失败 {}: {}", s.getId(), e.getMessage());
        }
    }

    private static WebSocketSession decorate(WebSocketSession raw) {
        return new ConcurrentWebSocketSessionDecorator(raw, SEND_TIMEOUT_MS, BUFFER_LIMIT);
    }

    private static Long userIdOf(WebSocketSession s) {
        Object v = s.getAttributes().get(ATTR_USER_ID);
        if (v == null) return null;
        if (v instanceof Number n) return n.longValue();
        try {
            return Long.parseLong(v.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
