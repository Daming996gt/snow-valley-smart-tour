package com.snowvalley.dto;

import jakarta.validation.constraints.Size;

/**
 * 匿名游客会话请求。只允许可选昵称，不接受 userId、openid 或角色。
 */
public class GuestSessionRequest {

    @Size(max = 64, message = "昵称长度不能超过 64")
    private String nickname;

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }
}
