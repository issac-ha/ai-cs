package com.aics.user.controller;

import com.aics.user.security.RequireRole;
import com.aics.common.Result;
import com.aics.user.dto.AgentStatusRequest;
import com.aics.user.dto.AgentView;
import com.aics.user.dto.CreateAgentRequest;
import com.aics.user.service.AgentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/agents")
@RequireRole("ADMIN")
public class AgentController {

    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    @GetMapping
    public Result<List<AgentView>> list() {
        return Result.success(agentService.list());
    }

    @PostMapping
    public Result<AgentView> create(@Valid @RequestBody CreateAgentRequest request) {
        return Result.success(agentService.create(request));
    }

    @PostMapping("/{id}/status")
    public Result<AgentView> updateStatus(@PathVariable Long id,
                                          @Valid @RequestBody AgentStatusRequest request) {
        return Result.success(agentService.updateStatus(id, request));
    }
}
