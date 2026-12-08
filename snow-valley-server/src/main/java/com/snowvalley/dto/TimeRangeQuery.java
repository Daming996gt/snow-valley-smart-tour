package com.snowvalley.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 必填时间范围查询。统计与日志接口共用，跨度上限 31 天。
 */
public class TimeRangeQuery {

    @NotBlank(message = "startTime 不能为空")
    private String startTime;

    @NotBlank(message = "endTime 不能为空")
    private String endTime;

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
}
