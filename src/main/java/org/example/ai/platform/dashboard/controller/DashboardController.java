package org.example.ai.platform.dashboard.controller;

import org.example.ai.platform.dashboard.dto.DashboardOverviewResponse;
import org.example.ai.platform.dashboard.service.DashboardService;
import org.example.ai.platform.security.SecurityUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;
    private final SecurityUtils securityUtils;

    public DashboardController(DashboardService dashboardService, SecurityUtils securityUtils) {
        this.dashboardService = dashboardService;
        this.securityUtils = securityUtils;
    }

    @GetMapping("/overview")
    public DashboardOverviewResponse overview() {
        return dashboardService.overview(securityUtils.currentUserId());
    }
}