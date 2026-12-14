package com.aics.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateSessionRequest(@NotBlank String enterpriseCode,
                                   @NotNull Long knowledgeBaseId,
                                   String customerName) {
}
