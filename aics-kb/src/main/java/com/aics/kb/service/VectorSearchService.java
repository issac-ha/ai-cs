package com.aics.kb.service;

import com.aics.common.BizException;
import com.aics.enterprise.entity.KnowledgeBaseEntity;
import com.aics.enterprise.service.KnowledgeBaseService;
import com.aics.kb.dto.ChunkSearchResult;
import com.aics.kb.mapper.DocumentChunkMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class VectorSearchService {

    private final KnowledgeBaseService knowledgeBaseService;
    private final EmbeddingService embeddingService;
    private final DocumentChunkMapper chunkMapper;

    public VectorSearchService(KnowledgeBaseService knowledgeBaseService,
                               EmbeddingService embeddingService,
                               DocumentChunkMapper chunkMapper) {
        this.knowledgeBaseService = knowledgeBaseService;
        this.embeddingService = embeddingService;
        this.chunkMapper = chunkMapper;
    }

    public List<ChunkSearchResult> search(Long knowledgeBaseId, String query, int limit) {
        validate(query, limit);
        KnowledgeBaseEntity knowledgeBase = knowledgeBaseService.get(knowledgeBaseId);
        return doSearch(knowledgeBase.getEnterpriseId(), knowledgeBaseId, query, limit);
    }

    public List<ChunkSearchResult> searchInEnterprise(Long knowledgeBaseId, Long enterpriseId,
                                                      String query, int limit) {
        validate(query, limit);
        knowledgeBaseService.getForEnterprise(knowledgeBaseId, enterpriseId);
        return doSearch(enterpriseId, knowledgeBaseId, query, limit);
    }

    private void validate(String query, int limit) {
        if (query == null || query.isBlank()) {
            throw new BizException("查询内容不能为空");
        }
        if (limit < 1 || limit > 10) {
            throw new BizException("检索数量必须在 1-10 之间");
        }
    }

    private List<ChunkSearchResult> doSearch(Long enterpriseId, Long knowledgeBaseId,
                                             String query, int limit) {
        float[] embedding = embeddingService.embed(query);
        return chunkMapper.searchSimilar(enterpriseId, knowledgeBaseId,
                VectorCodec.toPgVector(embedding), limit);
    }
}
