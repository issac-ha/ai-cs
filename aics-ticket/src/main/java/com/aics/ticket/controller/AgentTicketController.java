package com.aics.ticket.controller;

import com.aics.common.Result;
import com.aics.ticket.dto.CreateTicketRequest;
import com.aics.ticket.dto.TicketStatusRequest;
import com.aics.ticket.entity.TicketEntity;
import com.aics.ticket.service.TicketService;
import com.aics.user.security.RequireRole;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/agent/tickets")
@RequireRole({"AGENT", "ADMIN"})
public class AgentTicketController {

    private final TicketService ticketService;

    public AgentTicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping
    public Result<TicketEntity> create(@Valid @RequestBody CreateTicketRequest request) {
        return Result.success(ticketService.create(request));
    }

    @GetMapping
    public Result<List<TicketEntity>> list(@RequestParam(required = false) String status) {
        return Result.success(ticketService.list(status));
    }

    @PostMapping("/{ticketId}/status")
    public Result<TicketEntity> changeStatus(@PathVariable Long ticketId,
                                             @Valid @RequestBody TicketStatusRequest request) {
        return Result.success(ticketService.changeStatus(ticketId, request.status()));
    }
}
