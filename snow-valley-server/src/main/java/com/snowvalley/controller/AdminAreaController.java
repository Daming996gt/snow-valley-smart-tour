package com.snowvalley.controller;

import com.snowvalley.common.ClientIpResolver;
import com.snowvalley.common.PageResult;
import com.snowvalley.common.Result;
import com.snowvalley.dto.AdminAreaQuery;
import com.snowvalley.dto.AreaUpsertRequest;
import com.snowvalley.security.AuthPrincipal;
import com.snowvalley.security.JwtAuthInterceptor;
import com.snowvalley.service.ParkAdminService;
import com.snowvalley.vo.AdminAreaVO;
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
 * 管理端区域维护，要求 ADMIN 或 ADMIN_MANAGE。
 */
@RestController
@RequestMapping("/api/v1/admin/areas")
public class AdminAreaController {

    private final ParkAdminService parkAdminService;

    public AdminAreaController(ParkAdminService parkAdminService) {
        this.parkAdminService = parkAdminService;
    }

    @GetMapping
    public Result<PageResult<AdminAreaVO>> list(@Valid AdminAreaQuery query) {
        return Result.success(parkAdminService.listAreas(query));
    }

    @PostMapping
    public Result<AdminAreaVO> create(@Valid @RequestBody AreaUpsertRequest body,
                                      @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal,
                                      HttpServletRequest request) {
        return Result.success(parkAdminService.createArea(
                body, principal.id(), ClientIpResolver.resolve(request)));
    }

    @PutMapping("/{id}")
    public Result<AdminAreaVO> update(@PathVariable("id") long id,
                                      @Valid @RequestBody AreaUpsertRequest body,
                                      @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal,
                                      HttpServletRequest request) {
        return Result.success(parkAdminService.updateArea(
                id, body, principal.id(), ClientIpResolver.resolve(request)));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") long id,
                               @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal,
                               HttpServletRequest request) {
        parkAdminService.deleteArea(id, principal.id(), ClientIpResolver.resolve(request));
        return Result.success();
    }
}
