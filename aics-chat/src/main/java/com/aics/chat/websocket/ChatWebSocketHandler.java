package com.aics.chat.websocket;

import com.aics.chat.entity.ChatMessageEntity;
import com.aics.chat.entity.ChatSessionEntity;
import com.aics.chat.mapper.ChatSessionMapper;
import com.aics.chat.service.OnlineStatusService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.net.URI;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private final ConcurrentHashMap<String, Set<WebSocketSession>> connections = new ConcurrentHashMap<>();
    private final ChatSessionMapper sessionMapper;
    private final ObjectMapper objectMapper;
    private final OnlineStatusService onlineStatusService;

    public ChatWebSocketHandler(ChatSessionMapper sessionMapper, ObjectMapper objectMapper,
                                OnlineStatusService onlineStatusService) {
        this.sessionMapper = sessionMapper;
        this.objectMapper = objectMapper;
        this.onlineStatusService = onlineStatusService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession connection) throws IOException {
        String sessionKey = sessionKey(connection.getUri());
        Long count = sessionMapper.selectCount(new LambdaQueryWrapper<ChatSessionEntity>()
                .eq(ChatSessionEntity::getSessionKey, sessionKey));
        if (count == 0) {
            connection.close(CloseStatus.BAD_DATA);
            return;
        }
        connections.computeIfAbsent(sessionKey, key -> new CopyOnWriteArraySet<>()).add(connection);
        onlineStatusService.online(sessionKey);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession connection, CloseStatus status) {
        remove(connection);
        onlineStatusService.offline(sessionKey(connection.getUri()));
    }

    @Override
    public void handleTransportError(WebSocketSession connection, Throwable exception) throws IOException {
        remove(connection);
        onlineStatusService.offline(sessionKey(connection.getUri()));
        connection.close(CloseStatus.SERVER_ERROR);
    }

    public void sendToSession(String sessionKey, ChatMessageEntity message) throws IOException {
        Set<WebSocketSession> sessionConnections = connections.get(sessionKey);
        if (sessionConnections == null) {
            return;
        }
        TextMessage payload = new TextMessage(objectMapper.writeValueAsString(message));
        for (WebSocketSession connection : sessionConnections) {
            if (!connection.isOpen()) {
                remove(connection);
                continue;
            }
            synchronized (connection) {
                connection.sendMessage(payload);
            }
        }
    }

    @Scheduled(fixedDelay = 60000)
    public void refreshOnlineStatus() {
        connections.keySet().forEach(onlineStatusService::online);
    }

    private String sessionKey(URI uri) {
        String path = uri.getPath();
        return path.substring(path.lastIndexOf('/') + 1);
    }

    private void remove(WebSocketSession connection) {
        String sessionKey = sessionKey(connection.getUri());
        connections.computeIfPresent(sessionKey, (key, sessions) -> {
            sessions.remove(connection);
            return sessions.isEmpty() ? null : sessions;
        });
    }
}
