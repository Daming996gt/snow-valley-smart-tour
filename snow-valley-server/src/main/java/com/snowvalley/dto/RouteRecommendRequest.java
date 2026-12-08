package com.snowvalley.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.List;

/**
 * 路线推荐请求。项目 ID 先去重再由服务层校验数量上限 8，
 * 因此这里不限制原始数组长度；空数组、非数字 ID、非法偏好与时长范围在此拦截。
 */
public class RouteRecommendRequest {

    @NotBlank(message = "startAreaId 不能为空")
    @Pattern(regexp = "^[0-9]+$", message = "startAreaId 必须为数字字符串")
    private String startAreaId;

    @NotEmpty(message = "attractionIds 不能为空")
    private List<@NotBlank(message = "项目 ID 不能为空")
            @Pattern(regexp = "^[0-9]+$", message = "项目 ID 必须为数字字符串") String> attractionIds;

    @NotBlank(message = "preference 不能为空")
    @Pattern(regexp = "^(BALANCED|LESS_QUEUE|LESS_WALK|AVOID_CROWD)$",
            message = "preference 只能是 BALANCED、LESS_QUEUE、LESS_WALK 或 AVOID_CROWD")
    private String preference;

    @NotNull(message = "maxDuration 不能为空")
    @Min(value = 30, message = "maxDuration 不能小于 30")
    @Max(value = 480, message = "maxDuration 不能大于 480")
    private Integer maxDuration;

    public String getStartAreaId() { return startAreaId; }
    public void setStartAreaId(String startAreaId) { this.startAreaId = startAreaId; }
    public List<String> getAttractionIds() { return attractionIds; }
    public void setAttractionIds(List<String> attractionIds) { this.attractionIds = attractionIds; }
    public String getPreference() { return preference; }
    public void setPreference(String preference) { this.preference = preference; }
    public Integer getMaxDuration() { return maxDuration; }
    public void setMaxDuration(Integer maxDuration) { this.maxDuration = maxDuration; }
}
