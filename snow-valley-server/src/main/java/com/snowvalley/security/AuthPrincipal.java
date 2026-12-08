package com.snowvalley.security;

/**
 * 当前请求的身份主体。role 取自数据库，保证管理员停用与角色变更即时生效。
 */
public record AuthPrincipal(long id, String type, String role) {

    public boolean isGuest() {
        return JwtService.TYPE_GUEST.equals(type);
    }

    public boolean isAdmin() {
        return JwtService.TYPE_ADMIN.equals(type);
    }
}
