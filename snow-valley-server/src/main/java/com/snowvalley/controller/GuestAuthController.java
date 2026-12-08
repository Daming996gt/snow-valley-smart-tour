package com.snowvalley.controller;

import com.snowvalley.common.Result;
import com.snowvalley.dto.GuestSessionRequest;
import com.snowvalley.security.AuthPrincipal;
import com.snowvalley.security.JwtAuthInterceptor;
import com.snowvalley.service.AuthService;
import com.snowvalley.vo.AuthSessionVO;
import com.snowvalley.vo.GuestProfileVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 匿名游客会话与当前游客信息。
 * 身份只从令牌解析，请求体不接受 userId、openid 或角色。
 */
@RestController
@RequestMapping("/api/v1")
public class GuestAuthController {

    private final AuthService authService;

    public GuestAuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/guest/session")
    public Result<AuthSessionVO> createSession(
            @Valid @RequestBody(required = false) GuestSessionRequest body,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        String nickname = body == null ? null : body.getNickname();
        return Result.success(authService.createGuestSession(nickname, authorization));
    }

    @GetMapping("/users/me")
    public Result<GuestProfileVO> me(
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal) {
        return Result.success(authService.getGuestProfile(principal.id()));
    }
}
