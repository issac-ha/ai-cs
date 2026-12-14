package com.aics.ticket.dto;

import jakarta.validation.constraints.NotBlank;

public record TicketStatusRequest(@NotBlank String status) {
}
