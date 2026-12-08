package com.snowvalley.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 客流趋势查询。时间范围必填，跨度上限 31 天；场景与来源固定为当前生效值。
 */
public class CrowdTrendQuery {

    @Pattern(regexp = "^[0-9]+$", message = "areaId 必须为数字字符串")
    private String areaId;

    @NotBlank(message = "startTime 不能为空")
    private String startTime;

    @NotBlank(message = "endTime 不能为空")
    private String endTime;

    @Pattern(regexp = "^(hour|day)$", message = "granularity 只能是 hour 或 day")
    private String granularity = "hour";

    public String getAreaId() { return areaId; }
    public void setAreaId(String areaId) { this.areaId = areaId; }
    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
    public String getGranularity() { return granularity; }
    public void setGranularity(String granularity) { this.granularity = granularity; }
}
