package com.aics.kb.service;

import com.aics.common.BizException;
import com.aics.enterprise.entity.KnowledgeBaseEntity;
import com.aics.enterprise.service.KnowledgeBaseService;
import com.aics.kb.dto.ChunkSearchResult;
import com.aics.kb.mapper.DocumentChunkMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VectorSearchServiceTest {

    @Mock
    private KnowledgeBaseService knowledgeBaseService;
    @Mock
    private EmbeddingService embeddingService;
    @Mock
    private DocumentChunkMapper chunkMapper;
    @InjectMocks
    private VectorSearchService vectorSearchService;

    @Test
    void shouldSearchWithinOwnedKnowledgeBase() {
        KnowledgeBaseEntity knowledgeBase = new KnowledgeBaseEntity();
        knowledgeBase.setId(5L);
        knowledgeBase.setEnterpriseId(9L);
        when(knowledgeBaseService.get(5L)).thenReturn(knowledgeBase);
        when(embeddingService.embed("退货规则")).thenReturn(new float[1024]);
        ChunkSearchResult chunk = new ChunkSearchResult();
        chunk.setContent("支持七天无理由退货");
        chunk.setScore(0.91);
        when(chunkMapper.searchSimilar(anyLong(), anyLong(), anyString(), anyInt()))
                .thenReturn(List.of(chunk));

        List<ChunkSearchResult> results = vectorSearchService.search(5L, "退货规则", 3);

        assertEquals(1, results.size());
        assertEquals(0.91, results.get(0).getScore());
        verify(chunkMapper).searchSimilar(anyLong(), anyLong(), anyString(), anyInt());
    }

    @Test
    void shouldRejectInvalidLimit() {
        assertThrows(BizException.class, () -> vectorSearchService.search(5L, "退货", 20));
    }
}
