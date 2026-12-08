package com.snowvalley.vo;

/**
 * 排队记录。数据来自 queue_record，不做跨场景或跨来源补值。
 */
public class QueueRecordVO {

    private String id;
    private String attractionId;
    private String attractionName;
    private Integer waitingMinutes;
    private String dataSource;
    private String scenarioId;
    private Integer scenarioRevision;
    private String recordTime;
    private String createdBy;
    private Boolean backfill;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getAttractionId() { return attractionId; }
    public void setAttractionId(String attractionId) { this.attractionId = attractionId; }
    public String getAttractionName() { return attractionName; }
    public void setAttractionName(String attractionName) { this.attractionName = attractionName; }
    public Integer getWaitingMinutes() { return waitingMinutes; }
    public void setWaitingMinutes(Integer waitingMinutes) { this.waitingMinutes = waitingMinutes; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public String getScenarioId() { return scenarioId; }
    public void setScenarioId(String scenarioId) { this.scenarioId = scenarioId; }
    public Integer getScenarioRevision() { return scenarioRevision; }
    public void setScenarioRevision(Integer scenarioRevision) { this.scenarioRevision = scenarioRevision; }
    public String getRecordTime() { return recordTime; }
    public void setRecordTime(String recordTime) { this.recordTime = recordTime; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public Boolean getBackfill() { return backfill; }
    public void setBackfill(Boolean backfill) { this.backfill = backfill; }
}
