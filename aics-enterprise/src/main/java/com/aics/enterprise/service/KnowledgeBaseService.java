package com.aics.enterprise.service;

import com.aics.common.AuthContext;
import com.aics.common.BizException;
import com.aics.enterprise.dto.KnowledgeBaseRequest;
import com.aics.enterprise.entity.KnowledgeBaseEntity;
import com.aics.enterprise.mapper.KnowledgeBaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class KnowledgeBaseService {

    private final KnowledgeBaseMapper knowledgeBaseMapper;

    public KnowledgeBaseService(KnowledgeBaseMapper knowledgeBaseMapper) {
        this.knowledgeBaseMapper = knowledgeBaseMapper;
    }

    public KnowledgeBaseEntity create(KnowledgeBaseRequest request) {
        KnowledgeBaseEntity knowledgeBase = new KnowledgeBaseEntity();
        knowledgeBase.setEnterpriseId(currentEnterpriseId());
        knowledgeBase.setName(request.name());
        knowledgeBase.setDescription(request.description());
        knowledgeBaseMapper.insert(knowledgeBase);
        return knowledgeBase;
    }

    public List<KnowledgeBaseEntity> list() {
        return knowledgeBaseMapper.selectList(new LambdaQueryWrapper<KnowledgeBaseEntity>()
                .eq(KnowledgeBaseEntity::getEnterpriseId, currentEnterpriseId())
                .orderByDesc(KnowledgeBaseEntity::getId));
    }

    public KnowledgeBaseEntity get(Long id) {
        return getOwned(id);
    }

    public KnowledgeBaseEntity update(Long id, KnowledgeBaseRequest request) {
        KnowledgeBaseEntity knowledgeBase = getOwned(id);
        knowledgeBase.setName(request.name());
        knowledgeBase.setDescription(request.description());
        knowledgeBaseMapper.updateById(knowledgeBase);
        return knowledgeBase;
    }

    public void delete(Long id) {
        KnowledgeBaseEntity knowledgeBase = getOwned(id);
        knowledgeBaseMapper.deleteById(knowledgeBase.getId());
    }

    public KnowledgeBaseEntity getForEnterprise(Long id, Long enterpriseId) {
        KnowledgeBaseEntity knowledgeBase = knowledgeBaseMapper.selectOne(
                new LambdaQueryWrapper<KnowledgeBaseEntity>()
                        .eq(KnowledgeBaseEntity::getId, id)
                        .eq(KnowledgeBaseEntity::getEnterpriseId, enterpriseId));
        if (knowledgeBase == null) {
            throw new BizException(404, "知识库不存在");
        }
        return knowledgeBase;
    }

    private KnowledgeBaseEntity getOwned(Long id) {
        return getForEnterprise(id, currentEnterpriseId());
    }

    private Long currentEnterpriseId() {
        return AuthContext.get().enterpriseId();
    }
}
