package com.snowvalley.controller;

import com.snowvalley.common.PageResult;
import com.snowvalley.common.Result;
import com.snowvalley.dto.CrowdHistoryQuery;
import com.snowvalley.dto.CrowdTrendQuery;
import com.snowvalley.service.CrowdQueryService;
import com.snowvalley.vo.CrowdAreaVO;
import com.snowvalley.vo.CrowdAreasVO;
import com.snowvalley.vo.CrowdCurrentVO;
import com.snowvalley.vo.CrowdHistoryVO;
import com.snowvalley.vo.CrowdTrendPointVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 游客端客流查询。所有“当前值”按当前场景 + 当前来源取最新快照。
 */
@RestController
@RequestMapping("/api/v1/crowd")
public class CrowdController {

    private final CrowdQueryService crowdQueryService;

    public CrowdController(CrowdQueryService crowdQueryService) {
        this.crowdQueryService = crowdQueryService;
    }

    @GetMapping("/current")
    public Result<CrowdCurrentVO> current(
            @RequestParam(name = "scenarioId", required = false) String scenarioId) {
        return Result.success(crowdQueryService.getCurrent(scenarioId));
    }

    @GetMapping("/areas")
    public Result<CrowdAreasVO> areas(
            @RequestParam(name = "scenarioId", required = false) String scenarioId) {
        return Result.success(crowdQueryService.listAreas(scenarioId));
    }

    @GetMapping("/areas/{id}")
    public Result<CrowdAreaVO> area(@PathVariable("id") long id,
                                    @RequestParam(name = "scenarioId", required = false) String scenarioId) {
        return Result.success(crowdQueryService.getArea(id, scenarioId));
    }

    @GetMapping("/history")
    public Result<PageResult<CrowdHistoryVO>> history(@Valid CrowdHistoryQuery query) {
        return Result.success(crowdQueryService.history(query));
    }

    @GetMapping("/trend")
    public Result<List<CrowdTrendPointVO>> trend(@Valid CrowdTrendQuery query) {
        return Result.success(crowdQueryService.trend(query));
    }
}
