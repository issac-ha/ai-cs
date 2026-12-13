package com.aics.user.service;

import com.aics.user.config.JwtProperties;
import com.aics.user.entity.UserEntity;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class JwtServiceTest {

    @Test
    void shouldCreateSignedTokenWithUserClaims() {
        String secret = "0123456789abcdef0123456789abcdef0123456789abcdef";
        JwtProperties properties = new JwtProperties();
        properties.setSecret(secret);
        properties.setExpiration(Duration.ofHours(1));
        JwtService jwtService = new JwtService(properties);

        UserEntity user = new UserEntity();
        user.setId(7L);
        user.setEnterpriseId(3L);
        user.setUsername("admin");
        user.setRole("ADMIN");

        String token = jwtService.createToken(user);
        Claims claims = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                .build()
                .parseSignedClaims(token)
                .getPayload();

        assertNotNull(token);
        assertEquals("7", claims.getSubject());
        assertEquals(3L, ((Number) claims.get("enterpriseId")).longValue());
        assertEquals("ADMIN", claims.get("role", String.class));
    }
}
