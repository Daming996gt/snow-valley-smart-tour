package com.snowvalley.vo;

/**
 * 客流录入结果。backfill=true 表示补录时间早于已有最新记录，本次不参与“当前值”与预警判定。
 */
public class CrowdReportResultVO {

    private String recordId;
    private String areaId;
    private Integer visitorCount;
    private Double crowdIndex;
    private Integer crowdLevelIndex;
    private String crowdLevel;
    private boolean warningCreated;
    private WarningVO warning;
    private String recordTime;
    private String scenarioId;
    private String dataSource;
    private Integer scenarioRevision;
    private boolean backfill;

    public String getRecordId() { return recordId; }
    public void setRecordId(String recordId) { this.recordId = recordId; }
    public String getAreaId() { return areaId; }
    public void setAreaId(String areaId) { this.areaId = areaId; }
    public Integer getVisitorCount() { return visitorCount; }
    public void setVisitorCount(Integer visitorCount) { this.visitorCount = visitorCount; }
    public Double getCrowdIndex() { return crowdIndex; }
    public void setCrowdIndex(Double crowdIndex) { this.crowdIndex = crowdIndex; }
    public Integer getCrowdLevelIndex() { return crowdLevelIndex; }
    public void setCrowdLevelIndex(Integer crowdLevelIndex) { this.crowdLevelIndex = crowdLevelIndex; }
    public String getCrowdLevel() { return crowdLevel; }
    public void setCrowdLevel(String crowdLevel) { this.crowdLevel = crowdLevel; }
    public boolean getWarningCreated() { return warningCreated; }
    public void setWarningCreated(boolean warningCreated) { this.warningCreated = warningCreated; }
    public WarningVO getWarning() { return warning; }
    public void setWarning(WarningVO warning) { this.warning = warning; }
    public String getRecordTime() { return recordTime; }
    public void setRecordTime(String recordTime) { this.recordTime = recordTime; }
    public String getScenarioId() { return scenarioId; }
    public void setScenarioId(String scenarioId) { this.scenarioId = scenarioId; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public Integer getScenarioRevision() { return scenarioRevision; }
    public void setScenarioRevision(Integer scenarioRevision) { this.scenarioRevision = scenarioRevision; }
    public boolean getBackfill() { return backfill; }
    public void setBackfill(boolean backfill) { this.backfill = backfill; }
}
