package com.eatnow.module.push;

import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/** /ws/admin：管理端连接（按门店分组，SUPER 收全部） */
@Component
@RequiredArgsConstructor
public class AdminWsHandler extends TextWebSocketHandler {

    private final WsSessionRegistry registry;

    @Override
    public void afterConnectionEstablished(@NonNull WebSocketSession session) {
        registry.addAdmin(session);
    }

    @Override
    protected void handleTextMessage(@NonNull WebSocketSession session, @NonNull TextMessage message) {
        // 客户端可发 "PING"，回 PONG，其它消息忽略
        if ("PING".equalsIgnoreCase(message.getPayload().trim())) {
            try {
                session.sendMessage(new TextMessage("{\"type\":\"PONG\"}"));
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    public void afterConnectionClosed(@NonNull WebSocketSession session, @NonNull CloseStatus status) {
        registry.removeAdmin(session);
    }

    @Override
    public void handleTransportError(@NonNull WebSocketSession session, @NonNull Throwable exception) {
        registry.removeAdmin(session);
    }
}
