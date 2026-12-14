package com.aics.chat.service;

import com.aics.chat.entity.ChatMessageEntity;
import com.aics.chat.entity.ChatSessionEntity;
import com.aics.chat.mapper.ChatMessageMapper;
import com.aics.chat.mapper.ChatSessionMapper;
import com.aics.chat.websocket.ChatWebSocketHandler;
import com.aics.common.AuthContext;
import com.aics.common.BizException;
import com.aics.common.LoginUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgentSessionServiceTest {

    @Mock
    private ChatSessionMapper sessionMapper;
    @Mock
    private ChatMessageMapper messageMapper;
    @Mock
    private ChatWebSocketHandler chatWebSocketHandler;
    @InjectMocks
    private AgentSessionService agentSessionService;

    @AfterEach
    void clearContext() {
        AuthContext.clear();
    }

    @Test
    void shouldClaimWaitingSession() {
        AuthContext.set(new LoginUser(7L, 9L, "agent", "AGENT"));
        ChatSessionEntity session = new ChatSessionEntity();
        session.setId(30L);
        session.setEnterpriseId(9L);
        session.setStatus("WAITING_HUMAN");
        when(sessionMapper.selectOne(any())).thenReturn(session);
        when(sessionMapper.update(any(), any())).thenReturn(1);

        ChatSessionEntity claimed = agentSessionService.claim(30L);

        assertEquals(30L, claimed.getId());
        verify(sessionMapper).update(any(), any());
    }

    @Test
    void shouldRejectReplyFromAnotherAgent() {
        AuthContext.set(new LoginUser(7L, 9L, "agent", "AGENT"));
        ChatSessionEntity session = new ChatSessionEntity();
        session.setId(30L);
        session.setEnterpriseId(9L);
        session.setStatus("HUMAN");
        session.setAssignedAgentId(8L);
        when(sessionMapper.selectOne(any())).thenReturn(session);

        assertThrows(BizException.class, () -> agentSessionService.reply(30L, "你好"));
        verify(messageMapper, never()).insert(any(ChatMessageEntity.class));
    }
}
