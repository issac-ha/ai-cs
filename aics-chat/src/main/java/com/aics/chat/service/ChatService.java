package com.aics.chat.service;

import com.aics.chat.dto.ChatAnswer;
import com.aics.kb.dto.ChunkSearchResult;
import com.aics.kb.service.VectorSearchService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ChatService {

    private static final double SIMILARITY_THRESHOLD = 0.55;
    private static final String SYSTEM_PROMPT = """
            你是企业客服。只能根据用户提供的资料回答，不得补充资料之外的事实。
            资料不足时明确说明无法确定，并建议转人工客服。回答简洁、准确。
            """;

    private final VectorSearchService vectorSearchService;
    private final AiChatService aiChatService;

    public ChatService(VectorSearchService vectorSearchService, AiChatService aiChatService) {
        this.vectorSearchService = vectorSearchService;
        this.aiChatService = aiChatService;
    }

    public ChatAnswer answer(Long knowledgeBaseId, String question) {
        return buildAnswer(question, vectorSearchService.search(knowledgeBaseId, question, 5));
    }

    public ChatAnswer answer(Long knowledgeBaseId, Long enterpriseId, String question) {
        return buildAnswer(question,
                vectorSearchService.searchInEnterprise(knowledgeBaseId, enterpriseId, question, 5));
    }

    private ChatAnswer buildAnswer(String question, List<ChunkSearchResult> chunks) {
        if (chunks.isEmpty() || chunks.get(0).getScore() < SIMILARITY_THRESHOLD) {
            return new ChatAnswer("暂未找到足够的知识库资料，请转人工客服", true, List.of());
        }

        StringBuilder context = new StringBuilder();
        for (int i = 0; i < chunks.size(); i++) {
            context.append("[资料").append(i + 1).append("]\n")
                    .append(chunks.get(i).getContent()).append("\n\n");
        }
        String userPrompt = "参考资料：\n" + context + "\n用户问题：" + question;
        String answer = aiChatService.chat(SYSTEM_PROMPT, userPrompt);
        List<ChatAnswer.Citation> citations = chunks.stream()
                .map(chunk -> new ChatAnswer.Citation(chunk.getId(), chunk.getDocumentId(),
                        chunk.getContent(), chunk.getScore()))
                .toList();
        return new ChatAnswer(answer, false, citations);
    }
}
