package com.snowvalley.dto;

import jakarta.validation.constraints.Pattern;

/**
 * 管理端排队记录查询。时间参数可选，传了就必须成对且跨度不超过 31 天。
 */
public class AdminQueueQuery extends PageQuery {

    @Pattern(regexp = "^[0-9]+$", message = "attractionId 必须为数字字符串")
    private String attractionId;

    private String startTime;
    private String endTime;

    public String getAttractionId() { return attractionId; }
    public void setAttractionId(String attractionId) { this.attractionId = attractionId; }
    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
}
