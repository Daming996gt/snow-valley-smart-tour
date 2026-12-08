package com.snowvalley.controller;

import com.snowvalley.common.Result;
import com.snowvalley.service.ParkQueryService;
import com.snowvalley.vo.AreaDetailVO;
import com.snowvalley.vo.AreaVO;
import com.snowvalley.vo.AttractionVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 区域公开查询。
 */
@RestController
@RequestMapping("/api/v1/areas")
public class AreaController {

    private final ParkQueryService parkQueryService;

    public AreaController(ParkQueryService parkQueryService) {
        this.parkQueryService = parkQueryService;
    }

    @GetMapping
    public Result<List<AreaVO>> list(@RequestParam(value = "scenarioId", required = false) String scenarioId) {
        return Result.success(parkQueryService.listAreas(scenarioId));
    }

    @GetMapping("/{id}")
    public Result<AreaDetailVO> detail(@PathVariable("id") long id) {
        return Result.success(parkQueryService.getAreaDetail(id));
    }

    @GetMapping("/{id}/attractions")
    public Result<List<AttractionVO>> attractions(@PathVariable("id") long id) {
        return Result.success(parkQueryService.listAreaAttractions(id));
    }
}
