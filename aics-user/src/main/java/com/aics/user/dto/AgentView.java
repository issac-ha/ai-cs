package com.aics.user.dto;

import com.aics.user.entity.UserEntity;

public record AgentView(Long id, String username, String role, String status) {

    public static AgentView from(UserEntity user) {
        return new AgentView(user.getId(), user.getUsername(), user.getRole(), user.getStatus());
    }
}
