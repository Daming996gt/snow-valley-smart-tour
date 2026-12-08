package com.snowvalley.controller;

import com.snowvalley.common.PageResult;
import com.snowvalley.common.Result;
import com.snowvalley.dto.RouteHistoryQuery;
import com.snowvalley.dto.RouteRecommendRequest;
import com.snowvalley.dto.RouteSaveRequest;
import com.snowvalley.security.AuthPrincipal;
import com.snowvalley.security.JwtAuthInterceptor;
import com.snowvalley.service.RouteHistoryService;
import com.snowvalley.service.RouteService;
import com.snowvalley.vo.RouteHistoryItemVO;
import com.snowvalley.vo.RouteRecommendResultVO;
import com.snowvalley.vo.RouteSaveResultVO;
import com.snowvalley.vo.SavedRouteDetailVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 路线推荐、保存、历史与详情。
 * 推荐只读；保存使用后端签名凭据；静态 /history 与 /{id} 由路径匹配器优先选择字面量，
 * 且 {id} 限定为数字，避免与 history 冲突。
 */
@RestController
@RequestMapping("/api/v1/routes")
public class RouteController {

    private final RouteService routeService;
    private final RouteHistoryService routeHistoryService;

    public RouteController(RouteService routeService, RouteHistoryService routeHistoryService) {
        this.routeService = routeService;
        this.routeHistoryService = routeHistoryService;
    }

    @PostMapping("/recommend")
    public Result<RouteRecommendResultVO> recommend(@Valid @RequestBody RouteRecommendRequest request) {
        return Result.success(routeService.recommend(request));
    }

    @PostMapping("/save")
    public Result<RouteSaveResultVO> save(
            @Valid @RequestBody RouteSaveRequest body,
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal) {
        return Result.success(routeHistoryService.save(body, principal.id()));
    }

    @GetMapping("/history")
    public Result<PageResult<RouteHistoryItemVO>> history(
            @Valid RouteHistoryQuery query,
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal) {
        return Result.success(routeHistoryService.history(query, principal.id()));
    }

    @GetMapping("/{id:\\d+}")
    public Result<SavedRouteDetailVO> detail(
            @PathVariable("id") long id,
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal) {
        return Result.success(routeHistoryService.detail(id, principal.id()));
    }
}
