package com.snowvalley.vo;

/**
 * 匿名游客会话返回。
 */
public class AuthSessionVO {

    private String guestId;
    private String token;
    private String tokenType;
    private long expiresIn;

    public AuthSessionVO() {
    }

    public AuthSessionVO(String guestId, String token, String tokenType, long expiresIn) {
        this.guestId = guestId;
        this.token = token;
        this.tokenType = tokenType;
        this.expiresIn = expiresIn;
    }

    public String getGuestId() {
        return guestId;
    }

    public void setGuestId(String guestId) {
        this.guestId = guestId;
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
