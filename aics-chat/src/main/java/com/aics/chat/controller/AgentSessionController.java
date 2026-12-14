package com.aics.chat.controller;

import com.aics.chat.dto.SendMessageRequest;
import com.aics.chat.entity.ChatMessageEntity;
import com.aics.chat.entity.ChatSessionEntity;
import com.aics.chat.service.AgentSessionService;
import com.aics.user.security.RequireRole;
import com.aics.common.Result;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/agent/sessions")
@RequireRole({"AGENT", "ADMIN"})
public class AgentSessionController {

    private final AgentSessionService agentSessionService;

    public AgentSessionController(AgentSessionService agentSessionService) {
        this.agentSessionService = agentSessionService;
    }

    @GetMapping
    public Result<List<ChatSessionEntity>> list(
            @RequestParam(defaultValue = "WAITING_HUMAN") String status) {
        return Result.success(agentSessionService.list(status));
    }

    @PostMapping("/{sessionId}/claim")
    public Result<ChatSessionEntity> claim(@PathVariable Long sessionId) {
        return Result.success(agentSessionService.claim(sessionId));
    }

    @PostMapping("/{sessionId}/messages")
    public Result<ChatMessageEntity> reply(@PathVariable Long sessionId,
                                           @Valid @RequestBody SendMessageRequest request) {
        return Result.success(agentSessionService.reply(sessionId, request.content()));
    }

    @GetMapping("/{sessionId}/messages")
    public Result<List<ChatMessageEntity>> history(@PathVariable Long sessionId) {
        return Result.success(agentSessionService.history(sessionId));
    }
}
