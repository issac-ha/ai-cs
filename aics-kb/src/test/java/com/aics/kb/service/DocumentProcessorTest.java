package com.aics.kb.service;

import com.aics.kb.entity.DocumentChunkEntity;
import com.aics.kb.entity.DocumentEntity;
import com.aics.kb.mapper.DocumentChunkMapper;
import com.aics.kb.mapper.DocumentMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DocumentProcessorTest {

    @TempDir
    Path tempDir;
    @Mock
    private DocumentMapper documentMapper;
    @Mock
    private DocumentChunkMapper chunkMapper;
    @Mock
    private EmbeddingService embeddingService;

    @Test
    void shouldParseChunkAndEmbedDocument() throws Exception {
        Path source = tempDir.resolve("guide.txt");
        Files.writeString(source, "a".repeat(1200), StandardCharsets.UTF_8);
        DocumentEntity document = new DocumentEntity();
        document.setId(20L);
        document.setKnowledgeBaseId(5L);
        document.setEnterpriseId(9L);
        document.setOriginalName("guide.txt");
        document.setStoragePath(source.toString());
        document.setStatus("QUEUED");
        when(documentMapper.selectById(20L)).thenReturn(document);
        when(embeddingService.embed(anyString())).thenReturn(new float[1024]);
        when(chunkMapper.insert(any(DocumentChunkEntity.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, DocumentChunkEntity.class).setId(100L);
            return 1;
        });
        DocumentProcessor processor = new DocumentProcessor(documentMapper, chunkMapper,
                new DocumentParser(), new DocumentChunker(), embeddingService);

        processor.process(20L);

        assertEquals("SUCCESS", document.getStatus());
        verify(chunkMapper, times(3)).insert(any(DocumentChunkEntity.class));
        verify(chunkMapper, times(3)).updateEmbedding(any(), anyString());
    }
}
