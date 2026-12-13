package com.aics.enterprise.service;

import com.aics.common.AuthContext;
import com.aics.common.BizException;
import com.aics.common.LoginUser;
import com.aics.enterprise.dto.KnowledgeBaseRequest;
import com.aics.enterprise.entity.KnowledgeBaseEntity;
import com.aics.enterprise.mapper.KnowledgeBaseMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KnowledgeBaseServiceTest {

    @Mock
    private KnowledgeBaseMapper knowledgeBaseMapper;
    @InjectMocks
    private KnowledgeBaseService knowledgeBaseService;

    @BeforeEach
    void setUp() {
        AuthContext.set(new LoginUser(1L, 9L, "admin", "ADMIN"));
    }

    @AfterEach
    void tearDown() {
        AuthContext.clear();
    }

    @Test
    void shouldCreateKnowledgeBaseForCurrentEnterprise() {
        when(knowledgeBaseMapper.insert(any(KnowledgeBaseEntity.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, KnowledgeBaseEntity.class).setId(10L);
            return 1;
        });

        KnowledgeBaseEntity result = knowledgeBaseService.create(
                new KnowledgeBaseRequest("售后知识库", "常见售后问题"));

        assertEquals(10L, result.getId());
        assertEquals(9L, result.getEnterpriseId());
        assertEquals("售后知识库", result.getName());
    }

    @Test
    void shouldRejectKnowledgeBaseOutsideCurrentEnterprise() {
        when(knowledgeBaseMapper.selectOne(any())).thenReturn(null);

        BizException exception = assertThrows(BizException.class,
                () -> knowledgeBaseService.get(100L));

        assertEquals(404, exception.getCode());
    }
}
