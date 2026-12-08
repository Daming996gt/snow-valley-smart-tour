package com.snowvalley.controller;

import com.snowvalley.common.Result;
import com.snowvalley.dto.CrowdTrendQuery;
import com.snowvalley.dto.TimeRangeQuery;
import com.snowvalley.service.AdminStatsService;
import com.snowvalley.vo.AreaComparisonItemVO;
import com.snowvalley.vo.CrowdTrendPointVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理端统计分析（A09），要求 ADMIN 角色。
 * 趋势与区域对比共用当前场景/来源，导出由前端使用同一份查询结果生成。
 */
@RestController
@RequestMapping("/api/v1/admin/stats")
public class AdminStatsController {

    private final AdminStatsService adminStatsService;

    public AdminStatsController(AdminStatsService adminStatsService) {
        this.adminStatsService = adminStatsService;
    }

    @GetMapping("/trend")
    public Result<List<CrowdTrendPointVO>> trend(@Valid CrowdTrendQuery query) {
        return Result.success(adminStatsService.trend(query));
    }

    @GetMapping("/area-comparison")
    public Result<List<AreaComparisonItemVO>> areaComparison(@Valid TimeRangeQuery query) {
        return Result.success(adminStatsService.areaComparison(query));
    }
}
