package com.aics.ticket.controller;

import com.aics.common.Result;
import com.aics.ticket.dto.TicketEvaluationRequest;
import com.aics.ticket.entity.TicketEntity;
import com.aics.ticket.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/tickets")
public class PublicTicketController {

    private final TicketService ticketService;

    public PublicTicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping("/session/{sessionKey}")
    public Result<TicketEntity> getBySession(@PathVariable String sessionKey) {
        return Result.success(ticketService.getBySessionKey(sessionKey));
    }

    @PostMapping("/{ticketNo}/evaluation")
    public Result<TicketEntity> evaluate(@PathVariable String ticketNo,
                                         @Valid @RequestBody TicketEvaluationRequest request) {
        return Result.success(ticketService.evaluate(ticketNo, request.rating(), request.feedback()));
    }
}
