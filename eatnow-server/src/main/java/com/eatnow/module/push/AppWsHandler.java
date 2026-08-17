package com.eatnow.module.push;

import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/** /ws/app：顾客连接（按 userId） */
@Component
@RequiredArgsConstructor
public class AppWsHandler extends TextWebSocketHandler {

    private final WsSessionRegistry registry;

    @Override
    public void afterConnectionEstablished(@NonNull WebSocketSession session) {
        registry.addUser(session);
    }

    @Override
    protected void handleTextMessage(@NonNull WebSocketSession session, @NonNull TextMessage message) {
        if ("PING".equalsIgnoreCase(message.getPayload().trim())) {
            try {
                session.sendMessage(new TextMessage("{\"type\":\"PONG\"}"));
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    public void afterConnectionClosed(@NonNull WebSocketSession session, @NonNull CloseStatus status) {
        registry.removeUser(session);
    }

    @Override
    public void handleTransportError(@NonNull WebSocketSession session, @NonNull Throwable exception) {
        registry.removeUser(session);
    }
}
