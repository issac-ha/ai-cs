package com.aics.admin.service;

import com.aics.admin.dto.StatsOverview;
import com.aics.chat.entity.ChatSessionEntity;
import com.aics.chat.mapper.ChatSessionMapper;
import com.aics.common.AuthContext;
import com.aics.ticket.entity.TicketEntity;
import com.aics.ticket.mapper.TicketMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StatsService {

    private final ChatSessionMapper sessionMapper;
    private final TicketMapper ticketMapper;

    public StatsService(ChatSessionMapper sessionMapper, TicketMapper ticketMapper) {
        this.sessionMapper = sessionMapper;
        this.ticketMapper = ticketMapper;
    }

    public StatsOverview overview() {
        Long enterpriseId = AuthContext.get().enterpriseId();
        return new StatsOverview(
                countSessions(enterpriseId, null),
                countSessions(enterpriseId, "WAITING_HUMAN"),
                countSessions(enterpriseId, "HUMAN"),
                countTickets(enterpriseId, null),
                countTickets(enterpriseId, "PENDING"),
                countTickets(enterpriseId, "PROCESSING"),
                countTickets(enterpriseId, "RESOLVED"),
                averageRating(enterpriseId));
    }

    private long countSessions(Long enterpriseId, String status) {
        return sessionMapper.selectCount(new LambdaQueryWrapper<ChatSessionEntity>()
                .eq(ChatSessionEntity::getEnterpriseId, enterpriseId)
                .eq(status != null, ChatSessionEntity::getStatus, status));
    }

    private long countTickets(Long enterpriseId, String status) {
        return ticketMapper.selectCount(new LambdaQueryWrapper<TicketEntity>()
                .eq(TicketEntity::getEnterpriseId, enterpriseId)
                .eq(status != null, TicketEntity::getStatus, status));
    }

    private double averageRating(Long enterpriseId) {
        List<Object> values = ticketMapper.selectObjs(new QueryWrapper<TicketEntity>()
                .select("COALESCE(AVG(rating), 0) AS value")
                .eq("enterprise_id", enterpriseId)
                .isNotNull("rating"));
        return values.isEmpty() ? 0 : ((Number) values.get(0)).doubleValue();
    }
}
