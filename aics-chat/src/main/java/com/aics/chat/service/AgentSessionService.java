package com.aics.chat.service;

import com.aics.chat.entity.ChatMessageEntity;
import com.aics.chat.entity.ChatSessionEntity;
import com.aics.chat.mapper.ChatMessageMapper;
import com.aics.chat.mapper.ChatSessionMapper;
import com.aics.chat.websocket.ChatWebSocketHandler;
import com.aics.common.AuthContext;
import com.aics.common.BizException;
import com.aics.common.LoginUser;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AgentSessionService {

    private final ChatSessionMapper sessionMapper;
    private final ChatMessageMapper messageMapper;
    private final ChatWebSocketHandler chatWebSocketHandler;

    public AgentSessionService(ChatSessionMapper sessionMapper, ChatMessageMapper messageMapper,
                               ChatWebSocketHandler chatWebSocketHandler) {
        this.sessionMapper = sessionMapper;
        this.messageMapper = messageMapper;
        this.chatWebSocketHandler = chatWebSocketHandler;
    }

    public List<ChatSessionEntity> list(String status) {
        LoginUser user = AuthContext.get();
        LambdaQueryWrapper<ChatSessionEntity> query = new LambdaQueryWrapper<ChatSessionEntity>()
                .eq(ChatSessionEntity::getEnterpriseId, user.enterpriseId())
                .eq(ChatSessionEntity::getStatus, status)
                .orderByAsc(ChatSessionEntity::getCreatedAt);
        if ("AGENT".equals(user.role())) {
            query.and(wrapper -> wrapper.isNull(ChatSessionEntity::getAssignedAgentId)
                    .or().eq(ChatSessionEntity::getAssignedAgentId, user.userId()));
        }
        return sessionMapper.selectList(query);
    }

    public ChatSessionEntity claim(Long sessionId) {
        LoginUser user = AuthContext.get();
        getOwned(sessionId);
        int updated = sessionMapper.update(null, new UpdateWrapper<ChatSessionEntity>()
                .eq("id", sessionId)
                .eq("enterprise_id", user.enterpriseId())
                .eq("status", "WAITING_HUMAN")
                .set("status", "HUMAN")
                .set("assigned_agent_id", user.userId()));
        if (updated == 0) {
            throw new BizException(409, "会话已被其他坐席认领或当前不可认领");
        }
        return getOwned(sessionId);
    }

    public ChatMessageEntity reply(Long sessionId, String content) {
        LoginUser user = AuthContext.get();
        ChatSessionEntity session = getOwned(sessionId);
        if (!"HUMAN".equals(session.getStatus())
                || !user.userId().equals(session.getAssignedAgentId())) {
            throw new BizException(403, "请先认领该会话");
        }
        ChatMessageEntity message = new ChatMessageEntity();
        message.setSessionId(session.getId());
        message.setSenderType("AGENT");
        message.setContent(content);
        message.setCreatedAt(LocalDateTime.now());
        messageMapper.insert(message);
        try {
            chatWebSocketHandler.sendToSession(session.getSessionKey(), message);
        } catch (java.io.IOException ignored) {
            // 推送失败不回滚已保存消息，客户端可通过历史接口补取。
        }
        return message;
    }

    public List<ChatMessageEntity> history(Long sessionId) {
        ChatSessionEntity session = getOwned(sessionId);
        LoginUser user = AuthContext.get();
        if ("AGENT".equals(user.role()) && !user.userId().equals(session.getAssignedAgentId())) {
            throw new BizException(403, "只能查看自己认领的会话");
        }
        return messageMapper.selectList(new LambdaQueryWrapper<ChatMessageEntity>()
                .eq(ChatMessageEntity::getSessionId, sessionId)
                .orderByAsc(ChatMessageEntity::getId));
    }

    private ChatSessionEntity getOwned(Long sessionId) {
        ChatSessionEntity session = sessionMapper.selectOne(new LambdaQueryWrapper<ChatSessionEntity>()
                .eq(ChatSessionEntity::getId, sessionId)
                .eq(ChatSessionEntity::getEnterpriseId, AuthContext.get().enterpriseId()));
        if (session == null) {
            throw new BizException(404, "会话不存在");
        }
        return session;
    }
}
