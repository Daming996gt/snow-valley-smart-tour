package com.snowvalley.dto;

import jakarta.validation.constraints.Pattern;

/**
 * 管理端客流记录查询。时间参数可选，传了就必须成对且跨度不超过 31 天。
 */
public class AdminCrowdQuery extends PageQuery {

    @Pattern(regexp = "^[0-9]+$", message = "areaId 必须为数字字符串")
    private String areaId;

    @Pattern(regexp = "^(NORMAL|WEEKEND_PEAK|HOLIDAY_JAM)$",
            message = "scenarioId 只能是 NORMAL、WEEKEND_PEAK 或 HOLIDAY_JAM")
    private String scenarioId;

    @Pattern(regexp = "^(MOCK|MANUAL|DEVICE)$", message = "dataSource 只能是 MOCK、MANUAL 或 DEVICE")
    private String dataSource;

    private String startTime;
    private String endTime;

    public String getAreaId() { return areaId; }
    public void setAreaId(String areaId) { this.areaId = areaId; }
    public String getScenarioId() { return scenarioId; }
    public void setScenarioId(String scenarioId) { this.scenarioId = scenarioId; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
}
