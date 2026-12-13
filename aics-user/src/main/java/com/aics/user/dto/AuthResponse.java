package com.aics.user.dto;

public record AuthResponse(
        String token,
        String tokenType,
        Long userId,
        Long enterpriseId,
        String username,
        String role) {
}
