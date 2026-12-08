package com.snowvalley.controller;

import com.snowvalley.common.ClientIpResolver;
import com.snowvalley.common.Result;
import com.snowvalley.dto.ThresholdUpdateRequest;
import com.snowvalley.security.AuthPrincipal;
import com.snowvalley.security.JwtAuthInterceptor;
import com.snowvalley.service.ThresholdService;
import com.snowvalley.vo.ThresholdConfigVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端预警阈值配置，要求 ADMIN 角色。
 */
@RestController
@RequestMapping("/api/v1/admin/settings/thresholds")
public class AdminThresholdController {

    private final ThresholdService thresholdService;

    public AdminThresholdController(ThresholdService thresholdService) {
        this.thresholdService = thresholdService;
    }

    @GetMapping
    public Result<ThresholdConfigVO> get() {
        return Result.success(thresholdService.getConfig());
    }

    @PutMapping
    public Result<ThresholdConfigVO> update(
            @Valid @RequestBody ThresholdUpdateRequest body,
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal,
            HttpServletRequest request) {
        return Result.success(thresholdService.update(
                body, principal.id(), ClientIpResolver.resolve(request)));
    }
}
