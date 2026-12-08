package com.snowvalley.controller;

import com.snowvalley.common.Result;
import com.snowvalley.service.HomeService;
import com.snowvalley.vo.AttractionVO;
import com.snowvalley.vo.CrowdSummaryVO;
import com.snowvalley.vo.HomeOverviewVO;
import com.snowvalley.vo.NoticeVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 游客首页：概况、热门项目、客流概况与已发布公告。
 * 动态数据统一复用当前场景/来源的最新快照；缺失数据不补 0，也不返回累计入园人数。
 */
@RestController
@RequestMapping("/api/v1/home")
public class HomeController {

    private final HomeService homeService;

    public HomeController(HomeService homeService) {
        this.homeService = homeService;
    }

    @GetMapping("/overview")
    public Result<HomeOverviewVO> overview(
            @RequestParam(name = "scenarioId", required = false) String scenarioId) {
        return Result.success(homeService.overview(scenarioId));
    }

    @GetMapping("/hot-attractions")
    public Result<List<AttractionVO>> hotAttractions(
            @RequestParam(name = "limit", defaultValue = "5") int limit) {
        return Result.success(homeService.hotAttractions(limit));
    }

    @GetMapping("/crowd-summary")
    public Result<CrowdSummaryVO> crowdSummary() {
        return Result.success(homeService.crowdSummary());
    }

    @GetMapping("/notices")
    public Result<List<NoticeVO>> notices(
            @RequestParam(name = "limit", defaultValue = "3") int limit) {
        return Result.success(homeService.notices(limit));
    }
}
