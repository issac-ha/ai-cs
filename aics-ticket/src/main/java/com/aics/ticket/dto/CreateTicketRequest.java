package com.aics.ticket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateTicketRequest(
        @NotNull Long sessionId,
        @NotBlank @Size(max = 100) String title,
        @Size(max = 2000) String description,
        @NotBlank @Pattern(regexp = "LOW|MEDIUM|HIGH") String priority) {
}
