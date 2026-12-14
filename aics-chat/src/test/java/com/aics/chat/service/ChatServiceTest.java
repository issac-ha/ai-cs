package com.aics.chat.service;

import com.aics.chat.dto.ChatAnswer;
import com.aics.kb.dto.ChunkSearchResult;
import com.aics.kb.service.VectorSearchService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private VectorSearchService vectorSearchService;
    @Mock
    private AiChatService aiChatService;
    @InjectMocks
    private ChatService chatService;

    @Test
    void shouldAnswerFromRelevantKnowledge() {
        ChunkSearchResult chunk = new ChunkSearchResult();
        chunk.setId(10L);
        chunk.setDocumentId(20L);
        chunk.setContent("支持七天无理由退货");
        chunk.setScore(0.92);
        when(vectorSearchService.search(5L, "可以退货吗", 5)).thenReturn(List.of(chunk));
        when(aiChatService.chat(anyString(), contains("七天无理由退货"))).thenReturn("支持七天无理由退货。");

        ChatAnswer answer = chatService.answer(5L, "可以退货吗");

        assertFalse(answer.requiresHuman());
        assertEquals("支持七天无理由退货。", answer.answer());
        assertEquals(20L, answer.citations().get(0).documentId());
    }

    @Test
    void shouldRequireHumanWhenKnowledgeIsMissing() {
        when(vectorSearchService.search(5L, "未知问题", 5)).thenReturn(List.of());

        ChatAnswer answer = chatService.answer(5L, "未知问题");

        assertTrue(answer.requiresHuman());
        verifyNoInteractions(aiChatService);
    }
}
