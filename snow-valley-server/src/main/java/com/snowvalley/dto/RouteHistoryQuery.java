package com.snowvalley.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 历史路线查询。契约要求必须携带时间范围，跨度不超过 31 天。
 */
public class RouteHistoryQuery extends PageQuery {

    @NotBlank(message = "startTime 不能为空")
    private String startTime;

    @NotBlank(message = "endTime 不能为空")
    private String endTime;

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
}
