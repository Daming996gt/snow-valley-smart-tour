package com.snowvalley.controller;

import com.snowvalley.common.ClientIpResolver;
import com.snowvalley.common.Result;
import com.snowvalley.dto.MapConfigUpdateRequest;
import com.snowvalley.security.AuthPrincipal;
import com.snowvalley.security.JwtAuthInterceptor;
import com.snowvalley.service.AdminMapConfigService;
import com.snowvalley.vo.MapConfigVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端地图配置，要求 ADMIN 角色。坐标只影响示意图定位，不改变路网分钟边权。
 */
@RestController
@RequestMapping("/api/v1/admin/map-config")
public class AdminMapConfigController {

    private final AdminMapConfigService adminMapConfigService;

    public AdminMapConfigController(AdminMapConfigService adminMapConfigService) {
        this.adminMapConfigService = adminMapConfigService;
    }

    @GetMapping
    public Result<MapConfigVO> get() {
        return Result.success(adminMapConfigService.get());
    }

    @PutMapping
    public Result<MapConfigVO> update(
            @Valid @RequestBody MapConfigUpdateRequest body,
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal,
            HttpServletRequest request) {
        return Result.success(adminMapConfigService.update(
                body, principal.id(), ClientIpResolver.resolve(request)));
    }
}
