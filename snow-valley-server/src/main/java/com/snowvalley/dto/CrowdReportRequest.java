package com.snowvalley.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * 客流录入请求。recordTime 缺省为服务端当前时间；格式与时间边界由服务层校验。
 */
public class CrowdReportRequest {

    @NotBlank(message = "areaId 不能为空")
    @Pattern(regexp = "^[0-9]+$", message = "areaId 必须为数字字符串")
    private String areaId;

    @NotNull(message = "visitorCount 不能为空")
    @Min(value = 0, message = "visitorCount 不能为负数")
    @Max(value = 1000000, message = "visitorCount 不能超过 1000000")
    private Integer visitorCount;

    @NotBlank(message = "dataSource 不能为空")
    @Pattern(regexp = "^(MOCK|MANUAL|DEVICE)$", message = "dataSource 只能是 MOCK、MANUAL 或 DEVICE")
    private String dataSource;

    @Pattern(regexp = "^(NORMAL|WEEKEND_PEAK|HOLIDAY_JAM)$",
            message = "scenarioId 只能是 NORMAL、WEEKEND_PEAK 或 HOLIDAY_JAM")
    private String scenarioId;

    private String recordTime;

    public String getAreaId() { return areaId; }
    public void setAreaId(String areaId) { this.areaId = areaId; }
    public Integer getVisitorCount() { return visitorCount; }
    public void setVisitorCount(Integer visitorCount) { this.visitorCount = visitorCount; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public String getScenarioId() { return scenarioId; }
    public void setScenarioId(String scenarioId) { this.scenarioId = scenarioId; }
    public String getRecordTime() { return recordTime; }
    public void setRecordTime(String recordTime) { this.recordTime = recordTime; }
}
