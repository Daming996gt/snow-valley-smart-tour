package com.snowvalley.controller;

import com.snowvalley.common.Result;
import com.snowvalley.service.DashboardService;
import com.snowvalley.vo.DashboardVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端驾驶舱（A07/A08 概览）。要求管理员 JWT，由鉴权拦截器统一处理。
 */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminDashboardController {

    private final DashboardService dashboardService;

    public AdminDashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard")
    public Result<DashboardVO> dashboard(
            @RequestParam(name = "scenarioId", required = false) String scenarioId) {
        return Result.success(dashboardService.get(scenarioId));
    }
}
