package com.snowvalley.controller;

import com.snowvalley.common.ClientIpResolver;
import com.snowvalley.common.PageResult;
import com.snowvalley.common.Result;
import com.snowvalley.dto.AdminUpsertRequest;
import com.snowvalley.security.AuthPrincipal;
import com.snowvalley.security.JwtAuthInterceptor;
import com.snowvalley.service.AdminAccountService;
import com.snowvalley.vo.AdminAccountVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员账号管理（A10），仅 ADMIN_MANAGE 可访问，由鉴权拦截器统一校验。
 */
@RestController
@RequestMapping("/api/v1/admin/admins")
public class AdminAccountController {

    private final AdminAccountService adminAccountService;

    public AdminAccountController(AdminAccountService adminAccountService) {
        this.adminAccountService = adminAccountService;
    }

    @GetMapping
    public Result<PageResult<AdminAccountVO>> list(
            @RequestParam(name = "pageNum", defaultValue = "1") long pageNum,
            @RequestParam(name = "pageSize", defaultValue = "10") long pageSize) {
        return Result.success(adminAccountService.list(pageNum, pageSize));
    }

    @PostMapping
    public Result<AdminAccountVO> create(
            @Valid @RequestBody AdminUpsertRequest body,
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal,
            HttpServletRequest request) {
        return Result.success(adminAccountService.create(
                body, principal.id(), ClientIpResolver.resolve(request)));
    }

    @PutMapping("/{id}")
    public Result<AdminAccountVO> update(
            @PathVariable("id") long id,
            @Valid @RequestBody AdminUpsertRequest body,
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal,
            HttpServletRequest request) {
        return Result.success(adminAccountService.update(
                id, body, principal.id(), ClientIpResolver.resolve(request)));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @PathVariable("id") long id,
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal,
            HttpServletRequest request) {
        adminAccountService.delete(id, principal.id(), ClientIpResolver.resolve(request));
        return Result.success(null);
    }
}
