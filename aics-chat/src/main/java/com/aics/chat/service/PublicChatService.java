package com.aics.chat.service;

import com.aics.chat.dto.ChatAnswer;
import com.aics.chat.dto.ChatSessionResponse;
import com.aics.chat.dto.CreateSessionRequest;
import com.aics.chat.entity.ChatMessageEntity;
import com.aics.chat.entity.ChatSessionEntity;
import com.aics.chat.mapper.ChatMessageMapper;
import com.aics.chat.mapper.ChatSessionMapper;
import com.aics.common.BizException;
import com.aics.enterprise.service.KnowledgeBaseService;
import com.aics.user.entity.EnterpriseEntity;
import com.aics.user.mapper.EnterpriseMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class PublicChatService {

    private final EnterpriseMapper enterpriseMapper;
    private final KnowledgeBaseService knowledgeBaseService;
    private final ChatSessionMapper sessionMapper;
    private final ChatMessageMapper messageMapper;
    private final ChatService chatService;
    private final OnlineStatusService onlineStatusService;

    public PublicChatService(EnterpriseMapper enterpriseMapper,
                             KnowledgeBaseService knowledgeBaseService,
                             ChatSessionMapper sessionMapper,
                             ChatMessageMapper messageMapper,
                             ChatService chatService,
                             OnlineStatusService onlineStatusService) {
        this.enterpriseMapper = enterpriseMapper;
        this.knowledgeBaseService = knowledgeBaseService;
        this.sessionMapper = sessionMapper;
        this.messageMapper = messageMapper;
        this.chatService = chatService;
        this.onlineStatusService = onlineStatusService;
    }

    public ChatSessionResponse createSession(CreateSessionRequest request) {
        EnterpriseEntity enterprise = enterpriseMapper.selectOne(new LambdaQueryWrapper<EnterpriseEntity>()
                .eq(EnterpriseEntity::getCode, request.enterpriseCode()));
        if (enterprise == null || !"ACTIVE".equals(enterprise.getStatus())) {
            throw new BizException(404, "企业不存在或已停用");
        }
        knowledgeBaseService.getForEnterprise(request.knowledgeBaseId(), enterprise.getId());

        ChatSessionEntity session = new ChatSessionEntity();
        session.setSessionKey(UUID.randomUUID().toString());
        session.setEnterpriseId(enterprise.getId());
        session.setKnowledgeBaseId(request.knowledgeBaseId());
        session.setCustomerName(request.customerName());
        session.setStatus("AI");
        session.setCreatedAt(LocalDateTime.now());
        sessionMapper.insert(session);
        return new ChatSessionResponse(session.getSessionKey(), session.getStatus());
    }

    @Transactional
    public ChatAnswer sendMessage(String sessionKey, String content) {
        ChatSessionEntity session = getSession(sessionKey);
        saveMessage(session.getId(), "USER", content);
        if (!"AI".equals(session.getStatus())) {
            return new ChatAnswer("消息已记录，请等待人工客服回复", true, List.of());
        }

        ChatAnswer answer = chatService.answer(session.getKnowledgeBaseId(), session.getEnterpriseId(), content);
        saveMessage(session.getId(), "AI", answer.answer());
        if (answer.requiresHuman()) {
            session.setStatus("WAITING_HUMAN");
            sessionMapper.updateById(session);
        }
        return answer;
    }

    public List<ChatMessageEntity> history(String sessionKey) {
        ChatSessionEntity session = getSession(sessionKey);
        return messageMapper.selectList(new LambdaQueryWrapper<ChatMessageEntity>()
                .eq(ChatMessageEntity::getSessionId, session.getId())
                .orderByAsc(ChatMessageEntity::getId));
    }

    public boolean isOnline(String sessionKey) {
        getSession(sessionKey);
        return onlineStatusService.isOnline(sessionKey);
    }

    private ChatSessionEntity getSession(String sessionKey) {
        ChatSessionEntity session = sessionMapper.selectOne(new LambdaQueryWrapper<ChatSessionEntity>()
                .eq(ChatSessionEntity::getSessionKey, sessionKey));
        if (session == null) {
            throw new BizException(404, "会话不存在");
        }
        return session;
    }

    private void saveMessage(Long sessionId, String senderType, String content) {
        ChatMessageEntity message = new ChatMessageEntity();
        message.setSessionId(sessionId);
        message.setSenderType(senderType);
        message.setContent(content);
        message.setCreatedAt(LocalDateTime.now());
        messageMapper.insert(message);
    }
}
