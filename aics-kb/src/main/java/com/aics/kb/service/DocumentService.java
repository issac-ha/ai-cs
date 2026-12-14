package com.aics.kb.service;

import com.aics.common.AuthContext;
import com.aics.common.BizException;
import com.aics.enterprise.entity.KnowledgeBaseEntity;
import com.aics.enterprise.service.KnowledgeBaseService;
import com.aics.kb.entity.DocumentChunkEntity;
import com.aics.kb.entity.DocumentEntity;
import com.aics.kb.mapper.DocumentChunkMapper;
import com.aics.kb.mapper.DocumentMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class DocumentService {

    private final KnowledgeBaseService knowledgeBaseService;
    private final DocumentMapper documentMapper;
    private final DocumentChunkMapper chunkMapper;
    private final DocumentParser documentParser;
    private final DocumentChunker documentChunker;
    private final EmbeddingService embeddingService;
    private final Path storageRoot;

    public DocumentService(KnowledgeBaseService knowledgeBaseService,
                           DocumentMapper documentMapper,
                           DocumentChunkMapper chunkMapper,
                           DocumentParser documentParser,
                           DocumentChunker documentChunker,
                           EmbeddingService embeddingService,
                           @Value("${app.storage.path}") String storagePath) {
        this.knowledgeBaseService = knowledgeBaseService;
        this.documentMapper = documentMapper;
        this.chunkMapper = chunkMapper;
        this.documentParser = documentParser;
        this.documentChunker = documentChunker;
        this.embeddingService = embeddingService;
        this.storageRoot = Path.of(storagePath).toAbsolutePath().normalize();
    }

    public DocumentEntity upload(Long knowledgeBaseId, MultipartFile file) {
        if (file.isEmpty()) {
            throw new BizException("上传文件不能为空");
        }
        KnowledgeBaseEntity knowledgeBase = knowledgeBaseService.get(knowledgeBaseId);
        String originalName = file.getOriginalFilename() == null ? "unnamed" : file.getOriginalFilename();
        String extension = extensionOf(originalName);
        if (!List.of("txt", "md", "pdf").contains(extension)) {
            throw new BizException("仅支持 TXT、Markdown 和 PDF 文件");
        }

        Path destination = storageRoot.resolve(UUID.randomUUID() + "." + extension);
        try {
            Files.createDirectories(storageRoot);
            file.transferTo(destination);
        } catch (IOException e) {
            throw new BizException(500, "文件保存失败");
        }

        DocumentEntity document = new DocumentEntity();
        document.setKnowledgeBaseId(knowledgeBase.getId());
        document.setEnterpriseId(knowledgeBase.getEnterpriseId());
        document.setOriginalName(originalName);
        document.setStoragePath(destination.toString());
        document.setFileSize(file.getSize());
        document.setStatus("PROCESSING");
        documentMapper.insert(document);
        process(document, destination, extension);
        return document;
    }

    public List<DocumentEntity> list(Long knowledgeBaseId) {
        knowledgeBaseService.get(knowledgeBaseId);
        return documentMapper.selectList(new LambdaQueryWrapper<DocumentEntity>()
                .eq(DocumentEntity::getKnowledgeBaseId, knowledgeBaseId)
                .eq(DocumentEntity::getEnterpriseId, AuthContext.get().enterpriseId())
                .orderByDesc(DocumentEntity::getId));
    }

    private void process(DocumentEntity document, Path path, String extension) {
        try {
            List<String> chunks = documentChunker.chunk(documentParser.parse(path, extension));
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
        } catch (Exception e) {
            document.setStatus("FAILED");
            String message = e.getMessage() == null ? "未知错误" : e.getMessage();
            document.setErrorMessage(message.substring(0, Math.min(message.length(), 500)));
        }
        documentMapper.updateById(document);
    }

    private String extensionOf(String filename) {
        int index = filename.lastIndexOf('.');
        if (index < 0 || index == filename.length() - 1) {
            return "";
        }
        return filename.substring(index + 1).toLowerCase(Locale.ROOT);
    }
}
