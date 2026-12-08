package com.snowvalley.controller;

import com.snowvalley.common.ClientIpResolver;
import com.snowvalley.common.PageResult;
import com.snowvalley.common.Result;
import com.snowvalley.dto.AdminCrowdQuery;
import com.snowvalley.dto.CrowdReportRequest;
import com.snowvalley.security.AuthPrincipal;
import com.snowvalley.security.JwtAuthInterceptor;
import com.snowvalley.service.CrowdAdminService;
import com.snowvalley.vo.CrowdHistoryVO;
import com.snowvalley.vo.CrowdReportResultVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端客流录入与记录查询，要求 ADMIN 角色。
 */
@RestController
@RequestMapping("/api/v1/admin/crowd")
public class AdminCrowdController {

    private final CrowdAdminService crowdAdminService;

    public AdminCrowdController(CrowdAdminService crowdAdminService) {
        this.crowdAdminService = crowdAdminService;
    }

    @GetMapping
    public Result<PageResult<CrowdHistoryVO>> list(@Valid AdminCrowdQuery query) {
        return Result.success(crowdAdminService.listCrowd(query));
    }

    @PostMapping
    public Result<CrowdReportResultVO> create(
            @Valid @RequestBody CrowdReportRequest body,
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal,
            HttpServletRequest request) {
        return Result.success(crowdAdminService.createCrowd(
                body, principal.id(), ClientIpResolver.resolve(request)));
    }
}
