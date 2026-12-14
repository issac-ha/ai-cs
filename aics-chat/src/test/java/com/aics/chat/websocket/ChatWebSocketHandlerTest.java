package com.aics.chat.websocket;

import com.aics.chat.entity.ChatMessageEntity;
import com.aics.chat.mapper.ChatSessionMapper;
import com.aics.chat.service.OnlineStatusService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.net.URI;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatWebSocketHandlerTest {

    @Mock
    private ChatSessionMapper sessionMapper;
    @Mock
    private WebSocketSession connection;
    @Mock
    private OnlineStatusService onlineStatusService;

    @Test
    void shouldPushAgentMessageToConnectedVisitor() throws Exception {
        ChatWebSocketHandler handler = new ChatWebSocketHandler(sessionMapper,
                new ObjectMapper().findAndRegisterModules(), onlineStatusService);
        when(connection.getUri()).thenReturn(URI.create("ws://localhost/ws/chat/session-key"));
        when(sessionMapper.selectCount(any())).thenReturn(1L);
        when(connection.isOpen()).thenReturn(true);
        handler.afterConnectionEstablished(connection);

        ChatMessageEntity message = new ChatMessageEntity();
        message.setSessionId(30L);
        message.setSenderType("AGENT");
        message.setContent("人工客服回复");
        message.setCreatedAt(LocalDateTime.now());
        handler.sendToSession("session-key", message);

        verify(connection).sendMessage(any(TextMessage.class));
    }
}
