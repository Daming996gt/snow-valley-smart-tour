package com.snowvalley.vo;

/**
 * 管理员登录成功返回。token 为管理员 JWT，不包含密码或哈希。
 */
public class AdminSessionVO {

    private String adminId;
    private String username;
    private String role;
    private String token;
    private String tokenType;
    private long expiresIn;

    public AdminSessionVO() {
    }

    public AdminSessionVO(String adminId, String username, String role,
                          String token, String tokenType, long expiresIn) {
        this.adminId = adminId;
        this.username = username;
        this.role = role;
        this.token = token;
        this.tokenType = tokenType;
        this.expiresIn = expiresIn;
    }

    public String getAdminId() {
        return adminId;
    }

    public void setAdminId(String adminId) {
        this.adminId = adminId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getTokenType() {
        return tokenType;
    }

    public void setTokenType(String tokenType) {
        this.tokenType = tokenType;
    }

    public long getExpiresIn() {
        return expiresIn;
    }

    public void setExpiresIn(long expiresIn) {
        this.expiresIn = expiresIn;
    }
}
