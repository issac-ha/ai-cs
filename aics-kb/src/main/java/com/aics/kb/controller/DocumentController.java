package com.aics.kb.controller;

import com.aics.common.Result;
import com.aics.kb.entity.DocumentEntity;
import com.aics.kb.service.DocumentService;
import com.aics.user.security.RequireRole;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/knowledge-bases/{knowledgeBaseId}/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping
    @RequireRole("ADMIN")
    public Result<DocumentEntity> upload(@PathVariable Long knowledgeBaseId,
                                         @RequestParam MultipartFile file) {
        return Result.success(documentService.upload(knowledgeBaseId, file));
    }

    @GetMapping
    public Result<List<DocumentEntity>> list(@PathVariable Long knowledgeBaseId) {
        return Result.success(documentService.list(knowledgeBaseId));
    }
}
