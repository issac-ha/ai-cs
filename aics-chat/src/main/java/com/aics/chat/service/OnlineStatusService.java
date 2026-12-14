package com.aics.chat.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class OnlineStatusService {

    private static final Logger log = LoggerFactory.getLogger(OnlineStatusService.class);
    private static final Duration ONLINE_TTL = Duration.ofMinutes(5);
    private final StringRedisTemplate redisTemplate;

    public OnlineStatusService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void online(String sessionKey) {
        try {
            redisTemplate.opsForValue().set(key(sessionKey), "1", ONLINE_TTL);
        } catch (DataAccessException e) {
            log.warn("Redis 在线状态写入失败: {}", e.getMessage());
        }
    }

    public void offline(String sessionKey) {
        try {
            redisTemplate.delete(key(sessionKey));
        } catch (DataAccessException e) {
            log.warn("Redis 在线状态删除失败: {}", e.getMessage());
        }
    }

    public boolean isOnline(String sessionKey) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(key(sessionKey)));
        } catch (DataAccessException e) {
            log.warn("Redis 在线状态读取失败: {}", e.getMessage());
            return false;
        }
    }

    private String key(String sessionKey) {
        return "aics:session:online:" + sessionKey;
    }
}
