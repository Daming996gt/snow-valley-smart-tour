package com.snowvalley.controller;

import com.snowvalley.common.Result;
import com.snowvalley.service.ParkQueryService;
import com.snowvalley.vo.MapConfigVO;
import com.snowvalley.vo.ParkInfoVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 园区公开信息与示意图配置。
 */
@RestController
@RequestMapping("/api/v1/park")
public class ParkController {

    private final ParkQueryService parkQueryService;

    public ParkController(ParkQueryService parkQueryService) {
        this.parkQueryService = parkQueryService;
    }

    @GetMapping("/info")
    public Result<ParkInfoVO> info() {
        return Result.success(parkQueryService.getParkInfo());
    }

    @GetMapping("/map")
    public Result<MapConfigVO> map() {
        return Result.success(parkQueryService.getMapConfig());
    }
}
