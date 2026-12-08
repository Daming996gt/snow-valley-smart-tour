package com.snowvalley.controller;

import com.snowvalley.common.ClientIpResolver;
import com.snowvalley.common.Result;
import com.snowvalley.dto.AdminLoginRequest;
import com.snowvalley.service.AuthService;
import com.snowvalley.vo.AdminSessionVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员登录入口，不需要令牌；其余 /admin/** 由身份拦截器保护。
 */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminAuthController {

    private final AuthService authService;

    public AdminAuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public Result<AdminSessionVO> login(@Valid @RequestBody AdminLoginRequest body,
                                        HttpServletRequest request) {
        AdminSessionVO session = authService.login(
                body.getUsername(),
                body.getPassword(),
                ClientIpResolver.resolve(request)
        );
        return Result.success(session);
    }
}
