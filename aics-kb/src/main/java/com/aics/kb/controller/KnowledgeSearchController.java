package com.aics.kb.controller;

import com.aics.common.Result;
import com.aics.kb.dto.ChunkSearchResult;
import com.aics.kb.service.VectorSearchService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/knowledge-bases")
public class KnowledgeSearchController {

    private final VectorSearchService vectorSearchService;

    public KnowledgeSearchController(VectorSearchService vectorSearchService) {
        this.vectorSearchService = vectorSearchService;
    }

    @GetMapping("/{knowledgeBaseId}/search")
    public Result<List<ChunkSearchResult>> search(@PathVariable Long knowledgeBaseId,
                                                  @RequestParam String query,
                                                  @RequestParam(defaultValue = "5") int limit) {
        return Result.success(vectorSearchService.search(knowledgeBaseId, query, limit));
    }
}
