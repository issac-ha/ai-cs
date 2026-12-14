package com.aics.chat.dto;

import java.util.List;

public record ChatAnswer(String answer, boolean requiresHuman, List<Citation> citations) {

    public record Citation(Long chunkId, Long documentId, String content, Double score) {
    }
}
