package com.snowvalley.vo;

/**
 * 当前游客信息，不复用数据库实体。
 */
public class GuestProfileVO {

    private String id;
    private String nickname;
    private boolean isAnonymous;
    private String createdAt;

    public GuestProfileVO() {
    }

    public GuestProfileVO(String id, String nickname, boolean isAnonymous, String createdAt) {
        this.id = id;
        this.nickname = nickname;
        this.isAnonymous = isAnonymous;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public boolean getIsAnonymous() {
        return isAnonymous;
    }

    public void setIsAnonymous(boolean isAnonymous) {
        this.isAnonymous = isAnonymous;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
