package com.aics.kb.service;

import com.aics.kb.entity.DocumentChunkEntity;
import com.aics.kb.entity.DocumentEntity;
import com.aics.kb.mapper.DocumentChunkMapper;
import com.aics.kb.mapper.DocumentMapper;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

@Service
public class DocumentProcessor {

    private final DocumentMapper documentMapper;
    private final DocumentChunkMapper chunkMapper;
    private final DocumentParser documentParser;
    private final DocumentChunker documentChunker;
    private final EmbeddingService embeddingService;

    public DocumentProcessor(DocumentMapper documentMapper, DocumentChunkMapper chunkMapper,
                             DocumentParser documentParser, DocumentChunker documentChunker,
                             EmbeddingService embeddingService) {
        this.documentMapper = documentMapper;
        this.chunkMapper = chunkMapper;
        this.documentParser = documentParser;
        this.documentChunker = documentChunker;
        this.embeddingService = embeddingService;
    }

    public void process(Long documentId) {
        DocumentEntity document = documentMapper.selectById(documentId);
        if (document == null || "SUCCESS".equals(document.getStatus())) {
            return;
        }
        document.setStatus("PROCESSING");
        documentMapper.updateById(document);
        try {
            String extension = extensionOf(document.getOriginalName());
            List<String> chunks = documentChunker.chunk(documentParser.parse(
                    Path.of(document.getStoragePath()), extension));
            for (int i = 0; i < chunks.size(); i++) {
                DocumentChunkEntity chunk = new DocumentChunkEntity();
                chunk.setDocumentId(document.getId());
                chunk.setKnowledgeBaseId(document.getKnowledgeBaseId());
                chunk.setEnterpriseId(document.getEnterpriseId());
                chunk.setChunkIndex(i);
                chunk.setContent(chunks.get(i));
                chunkMapper.insert(chunk);
                float[] embedding = embeddingService.embed(chunk.getContent());
                chunkMapper.updateEmbedding(chunk.getId(), VectorCodec.toPgVector(embedding));
            }
            document.setStatus("SUCCESS");
            document.setErrorMessage(null);
        } catch (Exception e) {
            document.setStatus("FAILED");
            String message = e.getMessage() == null ? "未知错误" : e.getMessage();
            document.setErrorMessage(message.substring(0, Math.min(message.length(), 500)));
        }
        documentMapper.updateById(document);
    }

    private String extensionOf(String filename) {
        int index = filename.lastIndexOf('.');
        return index < 0 ? "" : filename.substring(index + 1).toLowerCase(Locale.ROOT);
    }
}
