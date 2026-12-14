package com.aics.user.dto;

public record AuthResponse(
        String token,
        String tokenType,
        Long userId,
        Long enterpriseId,
        String enterpriseCode,
        String username,
        String role) {
}
