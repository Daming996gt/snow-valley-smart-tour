package com.snowvalley.vo;

/**
 * 历史客流记录。crowdLevelIndex 与 crowdLevel 由存储的 crowdIndex 按统一规则推导。
 */
public class CrowdHistoryVO {

    private String id;
    private String areaId;
    private String areaCode;
    private String areaName;
    private Integer visitorCount;
    private Double crowdIndex;
    private Integer crowdLevelIndex;
    private String crowdLevel;
    private String dataSource;
    private String scenarioId;
    private String recordTime;
    private String createdBy;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getAreaId() { return areaId; }
    public void setAreaId(String areaId) { this.areaId = areaId; }
    public String getAreaCode() { return areaCode; }
    public void setAreaCode(String areaCode) { this.areaCode = areaCode; }
    public String getAreaName() { return areaName; }
    public void setAreaName(String areaName) { this.areaName = areaName; }
    public Integer getVisitorCount() { return visitorCount; }
    public void setVisitorCount(Integer visitorCount) { this.visitorCount = visitorCount; }
    public Double getCrowdIndex() { return crowdIndex; }
    public void setCrowdIndex(Double crowdIndex) { this.crowdIndex = crowdIndex; }
    public Integer getCrowdLevelIndex() { return crowdLevelIndex; }
    public void setCrowdLevelIndex(Integer crowdLevelIndex) { this.crowdLevelIndex = crowdLevelIndex; }
    public String getCrowdLevel() { return crowdLevel; }
    public void setCrowdLevel(String crowdLevel) { this.crowdLevel = crowdLevel; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public String getScenarioId() { return scenarioId; }
    public void setScenarioId(String scenarioId) { this.scenarioId = scenarioId; }
    public String getRecordTime() { return recordTime; }
    public void setRecordTime(String recordTime) { this.recordTime = recordTime; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
}
