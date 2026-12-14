package com.aics.kb.service;

import com.aics.common.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;

@Service
public class OllamaEmbeddingService implements EmbeddingService {

    private final RestClient restClient;
    private final String model;

    public OllamaEmbeddingService(
            @Value("${app.ai.ollama.base-url}") String baseUrl,
            @Value("${app.ai.ollama.embedding-model}") String model) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.model = model;
    }

    @Override
    public float[] embed(String text) {
        EmbeddingResponse response = restClient.post()
                .uri("/api/embeddings")
                .body(new EmbeddingRequest(model, text))
                .retrieve()
                .body(EmbeddingResponse.class);
        if (response == null || response.embedding() == null || response.embedding().size() != 1024) {
            throw new BizException(500, "Embedding 模型必须返回 1024 维向量");
        }
        float[] vector = new float[1024];
        for (int i = 0; i < response.embedding().size(); i++) {
            vector[i] = response.embedding().get(i).floatValue();
        }
        return vector;
    }

    private record EmbeddingRequest(String model, String prompt) {
    }

    private record EmbeddingResponse(List<Double> embedding) {
    }
}
