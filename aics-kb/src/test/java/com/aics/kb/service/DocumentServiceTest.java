package com.aics.kb.service;

import com.aics.enterprise.entity.KnowledgeBaseEntity;
import com.aics.enterprise.service.KnowledgeBaseService;
import com.aics.kb.entity.DocumentChunkEntity;
import com.aics.kb.entity.DocumentEntity;
import com.aics.kb.mapper.DocumentChunkMapper;
import com.aics.kb.mapper.DocumentMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    @TempDir
    Path tempDir;
    @Mock
    private KnowledgeBaseService knowledgeBaseService;
    @Mock
    private DocumentMapper documentMapper;
    @Mock
    private DocumentChunkMapper chunkMapper;
    @Mock
    private EmbeddingService embeddingService;

    @Test
    void shouldUploadParseChunkAndEmbedTextDocument() {
        DocumentService service = new DocumentService(knowledgeBaseService, documentMapper, chunkMapper,
                new DocumentParser(), new DocumentChunker(), embeddingService, tempDir.toString());
        KnowledgeBaseEntity knowledgeBase = new KnowledgeBaseEntity();
        knowledgeBase.setId(5L);
        knowledgeBase.setEnterpriseId(9L);
        when(knowledgeBaseService.get(5L)).thenReturn(knowledgeBase);
        when(embeddingService.embed(anyString())).thenReturn(new float[1024]);
        when(documentMapper.insert(any(DocumentEntity.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, DocumentEntity.class).setId(20L);
            return 1;
        });
        when(chunkMapper.insert(any(DocumentChunkEntity.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, DocumentChunkEntity.class).setId(100L);
            return 1;
        });
        MockMultipartFile file = new MockMultipartFile("file", "guide.txt", "text/plain",
                "a".repeat(1200).getBytes(StandardCharsets.UTF_8));

        DocumentEntity result = service.upload(5L, file);

        assertEquals("SUCCESS", result.getStatus());
        assertEquals(20L, result.getId());
        assertEquals(9L, result.getEnterpriseId());
        verify(chunkMapper, times(3)).insert(any(DocumentChunkEntity.class));
        verify(chunkMapper, times(3)).updateEmbedding(any(), anyString());
    }
}
