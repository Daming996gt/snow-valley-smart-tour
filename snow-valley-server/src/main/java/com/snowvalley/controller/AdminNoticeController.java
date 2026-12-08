package com.snowvalley.controller;

import com.snowvalley.common.ClientIpResolver;
import com.snowvalley.common.PageResult;
import com.snowvalley.common.Result;
import com.snowvalley.dto.AdminNoticeQuery;
import com.snowvalley.dto.NoticeUpsertRequest;
import com.snowvalley.security.AuthPrincipal;
import com.snowvalley.security.JwtAuthInterceptor;
import com.snowvalley.service.NoticeService;
import com.snowvalley.vo.NoticeVO;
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
 * 管理端公告维护，要求 ADMIN 角色。
 */
@RestController
@RequestMapping("/api/v1/admin/notices")
public class AdminNoticeController {

    private final NoticeService noticeService;

    public AdminNoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    @GetMapping
    public Result<PageResult<NoticeVO>> list(@Valid AdminNoticeQuery query) {
        return Result.success(noticeService.adminList(query));
    }

    @PostMapping
    public Result<NoticeVO> create(
            @Valid @RequestBody NoticeUpsertRequest body,
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal,
            HttpServletRequest request) {
        return Result.success(noticeService.create(
                body, principal.id(), ClientIpResolver.resolve(request)));
    }

    @PutMapping("/{id}")
    public Result<NoticeVO> update(
            @PathVariable("id") long id,
            @Valid @RequestBody NoticeUpsertRequest body,
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal,
            HttpServletRequest request) {
        return Result.success(noticeService.update(
                id, body, principal.id(), ClientIpResolver.resolve(request)));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @PathVariable("id") long id,
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal,
            HttpServletRequest request) {
        noticeService.delete(id, principal.id(), ClientIpResolver.resolve(request));
        return Result.success();
    }
}
