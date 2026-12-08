package com.snowvalley.vo;

/**
 * 单区域当前客流。无有效记录时数值字段为 null、dataAvailable=false，不能补成 0。
 */
public class CrowdAreaVO {

    private String areaId;
    private String areaCode;
    private String areaName;
    private Integer visitorCount;
    private Double crowdIndex;
    private Integer crowdLevelIndex;
    private String crowdLevel;
    private String dataQuality;
    private boolean dataAvailable;
    private String dataSource;
    private String scenarioId;
    private Integer scenarioRevision;
    private String recordTime;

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
    public String getDataQuality() { return dataQuality; }
    public void setDataQuality(String dataQuality) { this.dataQuality = dataQuality; }
    public boolean getDataAvailable() { return dataAvailable; }
    public void setDataAvailable(boolean dataAvailable) { this.dataAvailable = dataAvailable; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public String getScenarioId() { return scenarioId; }
    public void setScenarioId(String scenarioId) { this.scenarioId = scenarioId; }
    public Integer getScenarioRevision() { return scenarioRevision; }
    public void setScenarioRevision(Integer scenarioRevision) { this.scenarioRevision = scenarioRevision; }
    public String getRecordTime() { return recordTime; }
    public void setRecordTime(String recordTime) { this.recordTime = recordTime; }
}
