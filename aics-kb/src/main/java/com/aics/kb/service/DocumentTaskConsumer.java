package com.aics.kb.service;

import com.aics.kb.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class DocumentTaskConsumer {

    private final DocumentProcessor documentProcessor;

    public DocumentTaskConsumer(DocumentProcessor documentProcessor) {
        this.documentProcessor = documentProcessor;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE)
    public void consume(String documentId) {
        documentProcessor.process(Long.valueOf(documentId));
    }
}
