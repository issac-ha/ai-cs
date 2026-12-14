package com.aics.admin.controller;

import com.aics.admin.dto.StatsOverview;
import com.aics.admin.service.StatsService;
import com.aics.common.Result;
import com.aics.user.security.RequireRole;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/stats")
@RequireRole("ADMIN")
public class AdminStatsController {

    private final StatsService statsService;

    public AdminStatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/overview")
    public Result<StatsOverview> overview() {
        return Result.success(statsService.overview());
    }
}
