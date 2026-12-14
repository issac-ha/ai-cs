package com.aics.chat.controller;

import com.aics.chat.dto.ChatAnswer;
import com.aics.chat.dto.ChatRequest;
import com.aics.chat.service.ChatService;
import com.aics.common.Result;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/knowledge-bases/{knowledgeBaseId}/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public Result<ChatAnswer> chat(@PathVariable Long knowledgeBaseId,
                                   @Valid @RequestBody ChatRequest request) {
        return Result.success(chatService.answer(knowledgeBaseId, request.question()));
    }
}
