package com.aics.chat.service;

import com.aics.common.BizException;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class DeepSeekChatService implements AiChatService {

    private final ChatClient chatClient;

    public DeepSeekChatService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    @Override
    public String chat(String systemPrompt, String userPrompt) {
        String answer = chatClient.prompt()
                .system(systemPrompt)
                .user(userPrompt)
                .call()
                .content();
        if (answer == null || answer.isBlank()) {
            throw new BizException(500, "AI 未返回有效回答");
        }
        return answer.trim();
    }
}
