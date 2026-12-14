package com.aics.kb.service;

import com.aics.enterprise.entity.KnowledgeBaseEntity;
import com.aics.enterprise.service.KnowledgeBaseService;
import com.aics.kb.config.RabbitMQConfig;
import com.aics.kb.entity.DocumentEntity;
import com.aics.kb.mapper.DocumentMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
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
    private RabbitTemplate rabbitTemplate;

    @Test
    void shouldSaveDocumentAndPublishAsyncTask() {
        DocumentService service = new DocumentService(knowledgeBaseService,
                documentMapper, rabbitTemplate, tempDir.toString());
        KnowledgeBaseEntity knowledgeBase = new KnowledgeBaseEntity();
        knowledgeBase.setId(5L);
        knowledgeBase.setEnterpriseId(9L);
        when(knowledgeBaseService.get(5L)).thenReturn(knowledgeBase);
        when(documentMapper.insert(any(DocumentEntity.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, DocumentEntity.class).setId(20L);
            return 1;
        });
        MockMultipartFile file = new MockMultipartFile("file", "guide.txt", "text/plain",
                "退货规则".getBytes(StandardCharsets.UTF_8));

        DocumentEntity result = service.upload(5L, file);

        assertEquals("QUEUED", result.getStatus());
        assertEquals(20L, result.getId());
        assertEquals(9L, result.getEnterpriseId());
        verify(rabbitTemplate).convertAndSend(RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.ROUTING_KEY, "20");
    }
}
