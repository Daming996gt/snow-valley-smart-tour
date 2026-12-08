package com.snowvalley.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 添加收藏。用户身份来自令牌，请求体不接受 userId。
 */
public class FavoriteAddRequest {

    @NotBlank(message = "attractionId 不能为空")
    @Pattern(regexp = "^[0-9]+$", message = "attractionId 必须为数字字符串")
    private String attractionId;

    public String getAttractionId() { return attractionId; }
    public void setAttractionId(String attractionId) { this.attractionId = attractionId; }
}
