package com.snowvalley.controller;

import com.snowvalley.common.ClientIpResolver;
import com.snowvalley.common.PageResult;
import com.snowvalley.common.Result;
import com.snowvalley.dto.AdminAttractionQuery;
import com.snowvalley.dto.AttractionUpsertRequest;
import com.snowvalley.security.AuthPrincipal;
import com.snowvalley.security.JwtAuthInterceptor;
import com.snowvalley.service.ParkAdminService;
import com.snowvalley.vo.AdminAttractionVO;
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
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端项目维护，包含停用项目。要求 ADMIN 或 ADMIN_MANAGE。
 */
@RestController
@RequestMapping("/api/v1/admin/attractions")
public class AdminAttractionController {

    private final ParkAdminService parkAdminService;

    public AdminAttractionController(ParkAdminService parkAdminService) {
        this.parkAdminService = parkAdminService;
    }

    @GetMapping
    public Result<PageResult<AdminAttractionVO>> list(@Valid AdminAttractionQuery query) {
        return Result.success(parkAdminService.listAttractions(query));
    }

    @PostMapping
    public Result<AdminAttractionVO> create(
            @Valid @RequestBody AttractionUpsertRequest body,
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal,
            HttpServletRequest request) {
        return Result.success(parkAdminService.createAttraction(
                body, principal.id(), ClientIpResolver.resolve(request)));
    }

    @PutMapping("/{id}")
    public Result<AdminAttractionVO> update(
            @PathVariable("id") long id,
            @Valid @RequestBody AttractionUpsertRequest body,
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal,
            HttpServletRequest request) {
        return Result.success(parkAdminService.updateAttraction(
                id, body, principal.id(), ClientIpResolver.resolve(request)));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") long id,
                               @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal,
                               HttpServletRequest request) {
        parkAdminService.deleteAttraction(id, principal.id(), ClientIpResolver.resolve(request));
        return Result.success();
    }
}
