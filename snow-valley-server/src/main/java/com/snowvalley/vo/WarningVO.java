package com.snowvalley.vo;

/**
 * 预警视图。完整预警管理接口在后续步骤实现，本步用于客流录入与场景重查结果。
 */
public class WarningVO {

    private String id;
    private String areaId;
    private String areaCode;
    private String areaName;
    private String level;
    private Double crowdIndex;
    private Integer status;
    private String triggerTime;
    private String lastOverTime;
    private String handledBy;
    private String handledTime;
    private String handleReason;
    private String notice;
    private String resolvedTime;
    private String scenarioId;
    private String dataSource;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getAreaId() { return areaId; }
    public void setAreaId(String areaId) { this.areaId = areaId; }
    public String getAreaCode() { return areaCode; }
    public void setAreaCode(String areaCode) { this.areaCode = areaCode; }
    public String getAreaName() { return areaName; }
    public void setAreaName(String areaName) { this.areaName = areaName; }
    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
    public Double getCrowdIndex() { return crowdIndex; }
    public void setCrowdIndex(Double crowdIndex) { this.crowdIndex = crowdIndex; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public String getTriggerTime() { return triggerTime; }
    public void setTriggerTime(String triggerTime) { this.triggerTime = triggerTime; }
    public String getLastOverTime() { return lastOverTime; }
    public void setLastOverTime(String lastOverTime) { this.lastOverTime = lastOverTime; }
    public String getHandledBy() { return handledBy; }
    public void setHandledBy(String handledBy) { this.handledBy = handledBy; }
    public String getHandledTime() { return handledTime; }
    public void setHandledTime(String handledTime) { this.handledTime = handledTime; }
    public String getHandleReason() { return handleReason; }
    public void setHandleReason(String handleReason) { this.handleReason = handleReason; }
    public String getNotice() { return notice; }
    public void setNotice(String notice) { this.notice = notice; }
    public String getResolvedTime() { return resolvedTime; }
    public void setResolvedTime(String resolvedTime) { this.resolvedTime = resolvedTime; }
    public String getScenarioId() { return scenarioId; }
    public void setScenarioId(String scenarioId) { this.scenarioId = scenarioId; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
}
