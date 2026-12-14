package com.aics.admin.service;

import com.aics.admin.dto.StatsOverview;
import com.aics.chat.entity.ChatSessionEntity;
import com.aics.chat.mapper.ChatSessionMapper;
import com.aics.common.AuthContext;
import com.aics.ticket.entity.TicketEntity;
import com.aics.ticket.mapper.TicketMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

@Service
public class StatsService {

    private static final Logger log = LoggerFactory.getLogger(StatsService.class);
    private static final Duration CACHE_TTL = Duration.ofSeconds(30);
    private final ChatSessionMapper sessionMapper;
    private final TicketMapper ticketMapper;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public StatsService(ChatSessionMapper sessionMapper, TicketMapper ticketMapper,
                        StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.sessionMapper = sessionMapper;
        this.ticketMapper = ticketMapper;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    public StatsOverview overview() {
        Long enterpriseId = AuthContext.get().enterpriseId();
        String cacheKey = "aics:stats:overview:" + enterpriseId;
        try {
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                return objectMapper.readValue(cached, StatsOverview.class);
            }
        } catch (DataAccessException | JsonProcessingException e) {
            log.warn("统计缓存读取失败，回退数据库: {}", e.getMessage());
        }

        StatsOverview overview = loadOverview(enterpriseId);
        try {
            redisTemplate.opsForValue().set(cacheKey,
                    objectMapper.writeValueAsString(overview), CACHE_TTL);
        } catch (DataAccessException | JsonProcessingException e) {
            log.warn("统计缓存写入失败: {}", e.getMessage());
        }
        return overview;
    }

    private StatsOverview loadOverview(Long enterpriseId) {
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
