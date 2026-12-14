package com.aics.ticket.service;

import com.aics.chat.entity.ChatSessionEntity;
import com.aics.chat.mapper.ChatSessionMapper;
import com.aics.common.AuthContext;
import com.aics.common.BizException;
import com.aics.common.LoginUser;
import com.aics.ticket.dto.CreateTicketRequest;
import com.aics.ticket.entity.TicketEntity;
import com.aics.ticket.mapper.TicketMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class TicketService {

    private final TicketMapper ticketMapper;
    private final ChatSessionMapper sessionMapper;

    public TicketService(TicketMapper ticketMapper, ChatSessionMapper sessionMapper) {
        this.ticketMapper = ticketMapper;
        this.sessionMapper = sessionMapper;
    }

    public TicketEntity create(CreateTicketRequest request) {
        LoginUser user = AuthContext.get();
        ChatSessionEntity session = sessionMapper.selectOne(new LambdaQueryWrapper<ChatSessionEntity>()
                .eq(ChatSessionEntity::getId, request.sessionId())
                .eq(ChatSessionEntity::getEnterpriseId, user.enterpriseId()));
        if (session == null) {
            throw new BizException(404, "会话不存在");
        }
        if (!"HUMAN".equals(session.getStatus())
                || ("AGENT".equals(user.role()) && !user.userId().equals(session.getAssignedAgentId()))) {
            throw new BizException(400, "只能为本人已认领的人工会话创建工单");
        }
        Long existing = ticketMapper.selectCount(new LambdaQueryWrapper<TicketEntity>()
                .eq(TicketEntity::getSessionId, request.sessionId()));
        if (existing > 0) {
            throw new BizException(409, "该会话已创建工单");
        }

        LocalDateTime now = LocalDateTime.now();
        TicketEntity ticket = new TicketEntity();
        ticket.setTicketNo("TK" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase());
        ticket.setEnterpriseId(user.enterpriseId());
        ticket.setSessionId(request.sessionId());
        ticket.setTitle(request.title());
        ticket.setDescription(request.description());
        ticket.setPriority(request.priority());
        ticket.setStatus("PENDING");
        ticket.setAssigneeId(user.userId());
        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);
        ticketMapper.insert(ticket);
        return ticket;
    }

    public List<TicketEntity> list(String status) {
        LoginUser user = AuthContext.get();
        return ticketMapper.selectList(new LambdaQueryWrapper<TicketEntity>()
                .eq(TicketEntity::getEnterpriseId, user.enterpriseId())
                .eq("AGENT".equals(user.role()), TicketEntity::getAssigneeId, user.userId())
                .eq(status != null && !status.isBlank(), TicketEntity::getStatus, status)
                .orderByDesc(TicketEntity::getCreatedAt));
    }

    @Transactional
    public TicketEntity changeStatus(Long ticketId, String targetStatus) {
        TicketEntity ticket = getOwned(ticketId);
        boolean valid = ("PENDING".equals(ticket.getStatus()) && "PROCESSING".equals(targetStatus))
                || ("PROCESSING".equals(ticket.getStatus()) && "RESOLVED".equals(targetStatus));
        if (!valid) {
            throw new BizException("工单必须按 PENDING → PROCESSING → RESOLVED 流转");
        }
        ticket.setStatus(targetStatus);
        ticket.setUpdatedAt(LocalDateTime.now());
        if ("RESOLVED".equals(targetStatus)) {
            ticket.setClosedAt(LocalDateTime.now());
            ChatSessionEntity session = sessionMapper.selectById(ticket.getSessionId());
            session.setStatus("CLOSED");
            sessionMapper.updateById(session);
        }
        ticketMapper.updateById(ticket);
        return ticket;
    }

    public TicketEntity evaluate(String ticketNo, Integer rating, String feedback) {
        TicketEntity ticket = ticketMapper.selectOne(new LambdaQueryWrapper<TicketEntity>()
                .eq(TicketEntity::getTicketNo, ticketNo));
        if (ticket == null) {
            throw new BizException(404, "工单不存在");
        }
        if (!"RESOLVED".equals(ticket.getStatus())) {
            throw new BizException("工单完成后才能评价");
        }
        if (ticket.getRating() != null) {
            throw new BizException(409, "工单已评价，不能重复提交");
        }
        ticket.setRating(rating);
        ticket.setFeedback(feedback);
        ticket.setUpdatedAt(LocalDateTime.now());
        ticketMapper.updateById(ticket);
        return ticket;
    }

    public TicketEntity getBySessionKey(String sessionKey) {
        ChatSessionEntity session = sessionMapper.selectOne(new LambdaQueryWrapper<ChatSessionEntity>()
                .eq(ChatSessionEntity::getSessionKey, sessionKey));
        if (session == null) {
            throw new BizException(404, "会话不存在");
        }
        TicketEntity ticket = ticketMapper.selectOne(new LambdaQueryWrapper<TicketEntity>()
                .eq(TicketEntity::getSessionId, session.getId()));
        if (ticket == null) {
            throw new BizException(404, "该会话尚未创建工单");
        }
        return ticket;
    }

    private TicketEntity getOwned(Long ticketId) {
        LoginUser user = AuthContext.get();
        TicketEntity ticket = ticketMapper.selectOne(new LambdaQueryWrapper<TicketEntity>()
                .eq(TicketEntity::getId, ticketId)
                .eq(TicketEntity::getEnterpriseId, user.enterpriseId()));
        if (ticket == null) {
            throw new BizException(404, "工单不存在");
        }
        if ("AGENT".equals(user.role()) && !user.userId().equals(ticket.getAssigneeId())) {
            throw new BizException(403, "只能处理分配给本人的工单");
        }
        return ticket;
    }
}
