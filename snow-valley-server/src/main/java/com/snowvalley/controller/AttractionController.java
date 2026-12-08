package com.snowvalley.controller;

import com.snowvalley.common.PageResult;
import com.snowvalley.common.Result;
import com.snowvalley.dto.AttractionQuery;
import com.snowvalley.service.CrowdQueryService;
import com.snowvalley.service.ParkQueryService;
import com.snowvalley.vo.AttractionDetailVO;
import com.snowvalley.vo.AttractionStatusVO;
import com.snowvalley.vo.AttractionVO;
import com.snowvalley.vo.WaitTimeVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 项目公开查询。静态属性与动态等待时间分离，动态数据来自当前场景/来源的最新排队快照。
 */
@RestController
@RequestMapping("/api/v1/attractions")
public class AttractionController {

    private final ParkQueryService parkQueryService;
    private final CrowdQueryService crowdQueryService;

    public AttractionController(ParkQueryService parkQueryService,
                                CrowdQueryService crowdQueryService) {
        this.parkQueryService = parkQueryService;
        this.crowdQueryService = crowdQueryService;
    }

    @GetMapping
    public Result<PageResult<AttractionVO>> list(@Valid AttractionQuery query) {
        return Result.success(parkQueryService.listAttractions(query));
    }

    @GetMapping("/categories")
    public Result<List<String>> categories() {
        return Result.success(parkQueryService.listCategories());
    }

    @GetMapping("/{id}")
    public Result<AttractionDetailVO> detail(@PathVariable("id") long id) {
        return Result.success(parkQueryService.getAttractionDetail(id));
    }

    @GetMapping("/{id}/status")
    public Result<AttractionStatusVO> status(@PathVariable("id") long id) {
        return Result.success(parkQueryService.getAttractionStatus(id));
    }

    @GetMapping("/{id}/wait-time")
    public Result<WaitTimeVO> waitTime(@PathVariable("id") long id) {
        return Result.success(crowdQueryService.getWaitTime(id));
    }
}
