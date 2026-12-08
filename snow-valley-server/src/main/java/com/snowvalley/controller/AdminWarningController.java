package com.snowvalley.controller;

import com.snowvalley.common.ClientIpResolver;
import com.snowvalley.common.PageResult;
import com.snowvalley.common.Result;
import com.snowvalley.dto.AdminWarningQuery;
import com.snowvalley.dto.WarningHandleRequest;
import com.snowvalley.security.AuthPrincipal;
import com.snowvalley.security.JwtAuthInterceptor;
import com.snowvalley.service.WarningAdminService;
import com.snowvalley.vo.WarningVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端预警列表与处理（A08），要求 ADMIN 角色。
 */
@RestController
@RequestMapping("/api/v1/admin/warnings")
public class AdminWarningController {

    private final WarningAdminService warningAdminService;

    public AdminWarningController(WarningAdminService warningAdminService) {
        this.warningAdminService = warningAdminService;
    }

    @GetMapping
    public Result<PageResult<WarningVO>> list(@Valid AdminWarningQuery query) {
        return Result.success(warningAdminService.list(query));
    }

    @PutMapping("/{id}")
    public Result<WarningVO> handle(
            @PathVariable("id") long id,
            @Valid @RequestBody WarningHandleRequest body,
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal,
            HttpServletRequest request) {
        return Result.success(warningAdminService.handle(
                id, body, principal.id(), ClientIpResolver.resolve(request)));
    }
}
