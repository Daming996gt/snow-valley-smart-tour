package com.snowvalley.controller;

import com.snowvalley.common.ClientIpResolver;
import com.snowvalley.common.PageResult;
import com.snowvalley.common.Result;
import com.snowvalley.dto.AdminQueueQuery;
import com.snowvalley.dto.QueueReportRequest;
import com.snowvalley.security.AuthPrincipal;
import com.snowvalley.security.JwtAuthInterceptor;
import com.snowvalley.service.CrowdAdminService;
import com.snowvalley.vo.QueueRecordVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端排队录入与记录查询，要求 ADMIN 角色。
 */
@RestController
@RequestMapping("/api/v1/admin/queue")
public class AdminQueueController {

    private final CrowdAdminService crowdAdminService;

    public AdminQueueController(CrowdAdminService crowdAdminService) {
        this.crowdAdminService = crowdAdminService;
    }

    @GetMapping
    public Result<PageResult<QueueRecordVO>> list(@Valid AdminQueueQuery query) {
        return Result.success(crowdAdminService.listQueue(query));
    }

    @PostMapping
    public Result<QueueRecordVO> create(
            @Valid @RequestBody QueueReportRequest body,
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal,
            HttpServletRequest request) {
        return Result.success(crowdAdminService.createQueue(
                body, principal.id(), ClientIpResolver.resolve(request)));
    }
}
