package com.aics.chat.service;

import com.aics.chat.dto.ChatAnswer;
import com.aics.chat.dto.ChatSessionResponse;
import com.aics.chat.dto.CreateSessionRequest;
import com.aics.chat.entity.ChatSessionEntity;
import com.aics.chat.mapper.ChatMessageMapper;
import com.aics.chat.mapper.ChatSessionMapper;
import com.aics.enterprise.service.KnowledgeBaseService;
import com.aics.user.entity.EnterpriseEntity;
import com.aics.user.mapper.EnterpriseMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PublicChatServiceTest {

    @Mock
    private EnterpriseMapper enterpriseMapper;
    @Mock
    private KnowledgeBaseService knowledgeBaseService;
    @Mock
    private ChatSessionMapper sessionMapper;
    @Mock
    private ChatMessageMapper messageMapper;
    @Mock
    private ChatService chatService;
    @Mock
    private OnlineStatusService onlineStatusService;
    @InjectMocks
    private PublicChatService publicChatService;

    @Test
    void shouldCreatePublicSessionForActiveEnterprise() {
        EnterpriseEntity enterprise = new EnterpriseEntity();
        enterprise.setId(9L);
        enterprise.setCode("demo");
        enterprise.setStatus("ACTIVE");
        when(enterpriseMapper.selectOne(any())).thenReturn(enterprise);
        when(sessionMapper.insert(any(ChatSessionEntity.class))).thenReturn(1);

        ChatSessionResponse response = publicChatService.createSession(
                new CreateSessionRequest("demo", 5L, "访客"));

        assertFalse(response.sessionKey().isBlank());
        assertEquals("AI", response.status());
        verify(knowledgeBaseService).getForEnterprise(5L, 9L);
    }

    @Test
    void shouldWaitForHumanWhenAiCannotAnswer() {
        ChatSessionEntity session = new ChatSessionEntity();
        session.setId(30L);
        session.setEnterpriseId(9L);
        session.setKnowledgeBaseId(5L);
        session.setStatus("AI");
        when(sessionMapper.selectOne(any())).thenReturn(session);
        when(chatService.answer(5L, 9L, "不知道的问题"))
                .thenReturn(new ChatAnswer("请转人工客服", true, List.of()));

        ChatAnswer answer = publicChatService.sendMessage("session-key", "不知道的问题");

        assertTrue(answer.requiresHuman());
        assertEquals("WAITING_HUMAN", session.getStatus());
        verify(sessionMapper).updateById(session);
    }
}
