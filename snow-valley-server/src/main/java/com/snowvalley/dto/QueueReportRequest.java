package com.snowvalley.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * 排队录入请求。等待分钟上限 600；recordTime 规则与客流一致。
 */
public class QueueReportRequest {

    @NotBlank(message = "attractionId 不能为空")
    @Pattern(regexp = "^[0-9]+$", message = "attractionId 必须为数字字符串")
    private String attractionId;

    @NotNull(message = "waitingMinutes 不能为空")
    @Min(value = 0, message = "waitingMinutes 不能为负数")
    @Max(value = 600, message = "waitingMinutes 不能超过 600")
    private Integer waitingMinutes;

    @NotBlank(message = "dataSource 不能为空")
    @Pattern(regexp = "^(MOCK|MANUAL|DEVICE)$", message = "dataSource 只能是 MOCK、MANUAL 或 DEVICE")
    private String dataSource;

    @Pattern(regexp = "^(NORMAL|WEEKEND_PEAK|HOLIDAY_JAM)$",
            message = "scenarioId 只能是 NORMAL、WEEKEND_PEAK 或 HOLIDAY_JAM")
    private String scenarioId;

    private String recordTime;

    public String getAttractionId() { return attractionId; }
    public void setAttractionId(String attractionId) { this.attractionId = attractionId; }
    public Integer getWaitingMinutes() { return waitingMinutes; }
    public void setWaitingMinutes(Integer waitingMinutes) { this.waitingMinutes = waitingMinutes; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public String getScenarioId() { return scenarioId; }
    public void setScenarioId(String scenarioId) { this.scenarioId = scenarioId; }
    public String getRecordTime() { return recordTime; }
    public void setRecordTime(String recordTime) { this.recordTime = recordTime; }
}
