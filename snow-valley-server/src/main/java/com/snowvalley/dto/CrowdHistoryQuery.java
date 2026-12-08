package com.snowvalley.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 历史客流查询。时间范围必填，跨度上限 31 天；场景与来源缺省时使用当前生效值。
 */
public class CrowdHistoryQuery extends PageQuery {

    @Pattern(regexp = "^[0-9]+$", message = "areaId 必须为数字字符串")
    private String areaId;

    @NotBlank(message = "startTime 不能为空")
    private String startTime;

    @NotBlank(message = "endTime 不能为空")
    private String endTime;

    @Pattern(regexp = "^(NORMAL|WEEKEND_PEAK|HOLIDAY_JAM)$",
            message = "scenarioId 只能是 NORMAL、WEEKEND_PEAK 或 HOLIDAY_JAM")
    private String scenarioId;

    @Pattern(regexp = "^(MOCK|MANUAL|DEVICE)$", message = "dataSource 只能是 MOCK、MANUAL 或 DEVICE")
    private String dataSource;

    public String getAreaId() { return areaId; }
    public void setAreaId(String areaId) { this.areaId = areaId; }
    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
    public String getScenarioId() { return scenarioId; }
    public void setScenarioId(String scenarioId) { this.scenarioId = scenarioId; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
}
