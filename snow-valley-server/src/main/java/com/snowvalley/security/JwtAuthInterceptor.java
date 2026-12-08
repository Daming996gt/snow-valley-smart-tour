package com.snowvalley.security;

import com.snowvalley.common.BusinessException;
import com.snowvalley.common.ResultCode;
import com.snowvalley.entity.SysAdmin;
import com.snowvalley.entity.SysUser;
import com.snowvalley.mapper.SysAdminMapper;
import com.snowvalley.mapper.SysUserMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 身份拦截器：按契约将 /api/v1 下的路径分为公开、游客、管理员、管理员管理四类。
 * 令牌缺失或无效返回 401；身份类型不匹配或角色不足返回 403。
 * 每次请求都回查数据库状态，管理员停用与角色变更即时生效。
 */
@Component
public class JwtAuthInterceptor implements HandlerInterceptor {

    public static final String PRINCIPAL_ATTRIBUTE = "authPrincipal";

    private static final String API_PREFIX = "/api/v1";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final SysAdminMapper sysAdminMapper;
    private final SysUserMapper sysUserMapper;

    public JwtAuthInterceptor(JwtService jwtService,
                              SysAdminMapper sysAdminMapper,
                              SysUserMapper sysUserMapper) {
        this.jwtService = jwtService;
        this.sysAdminMapper = sysAdminMapper;
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        AuthPolicy policy = resolvePolicy(request);
        if (policy == AuthPolicy.PUBLIC) {
            return true;
        }

        String authorization = request.getHeader("Authorization");
        if (!hasBearerPrefix(authorization)) {
            throw unauthorized("请先登录");
        }

        String token = authorization.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            throw unauthorized("请先登录");
        }

        JwtClaims claims;
        try {
            claims = jwtService.parse(token);
        } catch (TokenValidationException ex) {
            throw unauthorized(ex.getMessage());
        }

        AuthPrincipal principal = loadPrincipal(claims);
        request.setAttribute(PRINCIPAL_ATTRIBUTE, principal);
        requireRole(policy, principal);
        return true;
    }

    private AuthPrincipal loadPrincipal(JwtClaims claims) {
        if (JwtService.TYPE_GUEST.equals(claims.type())) {
            SysUser user = sysUserMapper.findById(claims.subjectId());
            if (user == null
                    || !Integer.valueOf(1).equals(user.getIsAnonymous())
                    || !Integer.valueOf(0).equals(user.getDeleted())) {
                throw unauthorized("游客身份已失效，请重新进入");
            }
            return new AuthPrincipal(user.getId(), JwtService.TYPE_GUEST, JwtService.ROLE_GUEST);
        }

        SysAdmin admin = sysAdminMapper.findById(claims.subjectId());
        if (admin == null
                || !Integer.valueOf(1).equals(admin.getStatus())
                || !Integer.valueOf(0).equals(admin.getDeleted())) {
            throw unauthorized("管理员账号已停用或不存在");
        }
        if (!JwtService.ROLE_ADMIN.equals(admin.getRole())
                && !JwtService.ROLE_ADMIN_MANAGE.equals(admin.getRole())) {
            throw unauthorized("管理员角色配置无效");
        }
        // 资料、角色、状态或密码变更都会递增 token_version，旧令牌在此统一失效。
        int currentVersion = admin.getTokenVersion() == null ? 0 : admin.getTokenVersion();
        if (claims.tokenVersion() != currentVersion) {
            throw unauthorized("账号信息已变更，请重新登录");
        }
        return new AuthPrincipal(admin.getId(), JwtService.TYPE_ADMIN, admin.getRole());
    }

    private void requireRole(AuthPolicy policy, AuthPrincipal principal) {
        if (policy == AuthPolicy.GUEST) {
            if (!principal.isGuest()) {
                throw forbidden();
            }
            return;
        }

        if (!principal.isAdmin()) {
            throw forbidden();
        }
        if (policy == AuthPolicy.ADMIN_MANAGE
                && !JwtService.ROLE_ADMIN_MANAGE.equals(principal.role())) {
            throw forbidden();
        }
    }

    private AuthPolicy resolvePolicy(HttpServletRequest request) {
        String path = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }
        if (!path.startsWith(API_PREFIX)) {
            return AuthPolicy.PUBLIC;
        }

        String relative = path.substring(API_PREFIX.length());
        if (relative.isEmpty()) {
            relative = "/";
        }

        if (relative.equals("/health")
                || relative.equals("/guest/session")
                || relative.equals("/admin/login")) {
            return AuthPolicy.PUBLIC;
        }

        if (relative.startsWith("/admin/admins")) {
            return AuthPolicy.ADMIN_MANAGE;
        }
        if (relative.startsWith("/admin/")) {
            return AuthPolicy.ADMIN;
        }

        if (relative.startsWith("/home")
                || relative.startsWith("/park/")
                || relative.startsWith("/areas")
                || relative.startsWith("/attractions")
                || relative.startsWith("/crowd")) {
            return AuthPolicy.PUBLIC;
        }
        if (relative.equals("/routes/recommend")) {
            return AuthPolicy.PUBLIC;
        }

        if (relative.equals("/users/me")
                || relative.startsWith("/favorites")
                || relative.equals("/feedback")
                || relative.equals("/routes/history")
                || relative.equals("/routes/save")) {
            return AuthPolicy.GUEST;
        }
        if ("GET".equalsIgnoreCase(request.getMethod()) && relative.matches("^/routes/\\d+$")) {
            return AuthPolicy.GUEST;
        }

        // 未列入白名单的新接口默认需要游客身份，避免新增接口被意外公开。
        return AuthPolicy.GUEST;
    }

    private BusinessException unauthorized(String message) {
        return new BusinessException(ResultCode.UNAUTHORIZED, message);
    }

    private BusinessException forbidden() {
        return new BusinessException(ResultCode.FORBIDDEN, "权限不足");
    }

    private boolean hasBearerPrefix(String authorization) {
        return authorization != null
                && authorization.length() > BEARER_PREFIX.length()
                && authorization.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length());
    }

    private enum AuthPolicy {
        PUBLIC,
        GUEST,
        ADMIN,
        ADMIN_MANAGE
    }
}
