package com.aics.enterprise.controller;

import com.aics.common.Result;
import com.aics.enterprise.dto.KnowledgeBaseRequest;
import com.aics.enterprise.entity.KnowledgeBaseEntity;
import com.aics.enterprise.service.KnowledgeBaseService;
import com.aics.user.security.RequireRole;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/knowledge-bases")
public class KnowledgeBaseController {

    private final KnowledgeBaseService knowledgeBaseService;

    public KnowledgeBaseController(KnowledgeBaseService knowledgeBaseService) {
        this.knowledgeBaseService = knowledgeBaseService;
    }

    @PostMapping
    @RequireRole("ADMIN")
    public Result<KnowledgeBaseEntity> create(@Valid @RequestBody KnowledgeBaseRequest request) {
        return Result.success(knowledgeBaseService.create(request));
    }

    @GetMapping
    public Result<List<KnowledgeBaseEntity>> list() {
        return Result.success(knowledgeBaseService.list());
    }

    @GetMapping("/{id}")
    public Result<KnowledgeBaseEntity> get(@PathVariable Long id) {
        return Result.success(knowledgeBaseService.get(id));
    }

    @PutMapping("/{id}")
    @RequireRole("ADMIN")
    public Result<KnowledgeBaseEntity> update(@PathVariable Long id,
                                               @Valid @RequestBody KnowledgeBaseRequest request) {
        return Result.success(knowledgeBaseService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @RequireRole("ADMIN")
    public Result<Void> delete(@PathVariable Long id) {
        knowledgeBaseService.delete(id);
        return Result.success();
    }
}
