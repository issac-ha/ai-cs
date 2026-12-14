package com.aics.chat.controller;

import com.aics.chat.dto.ChatAnswer;
import com.aics.chat.dto.ChatSessionResponse;
import com.aics.chat.dto.CreateSessionRequest;
import com.aics.chat.dto.SendMessageRequest;
import com.aics.chat.entity.ChatMessageEntity;
import com.aics.chat.service.PublicChatService;
import com.aics.common.Result;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/public/chat")
public class PublicChatController {

    private final PublicChatService publicChatService;

    public PublicChatController(PublicChatService publicChatService) {
        this.publicChatService = publicChatService;
    }

    @PostMapping("/sessions")
    public Result<ChatSessionResponse> createSession(@Valid @RequestBody CreateSessionRequest request) {
        return Result.success(publicChatService.createSession(request));
    }

    @PostMapping("/sessions/{sessionKey}/messages")
    public Result<ChatAnswer> sendMessage(@PathVariable String sessionKey,
                                          @Valid @RequestBody SendMessageRequest request) {
        return Result.success(publicChatService.sendMessage(sessionKey, request.content()));
    }

    @GetMapping("/sessions/{sessionKey}/online")
    public Result<Boolean> online(@PathVariable String sessionKey) {
        return Result.success(publicChatService.isOnline(sessionKey));
    }

    @GetMapping("/sessions/{sessionKey}/messages")
    public Result<List<ChatMessageEntity>> history(@PathVariable String sessionKey) {
        return Result.success(publicChatService.history(sessionKey));
    }
}
