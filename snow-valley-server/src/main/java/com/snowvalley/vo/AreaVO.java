package com.snowvalley.vo;

/**
 * 区域公开视图。客流字段在步骤 07 暂不填充，统一标记 UNKNOWN。
 */
public class AreaVO {

    private String id;
    private String areaCode;
    private String areaName;
    private Double centerX;
    private Double centerY;
    private Integer capacity;
    private Integer isOpen;
    private String description;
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

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getAreaCode() {
        return areaCode;
    }

    public void setAreaCode(String areaCode) {
        this.areaCode = areaCode;
    }

    public String getAreaName() {
        return areaName;
    }

    public void setAreaName(String areaName) {
        this.areaName = areaName;
    }

    public Double getCenterX() {
        return centerX;
    }

    public void setCenterX(Double centerX) {
        this.centerX = centerX;
    }

    public Double getCenterY() {
        return centerY;
    }

    public void setCenterY(Double centerY) {
        this.centerY = centerY;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public Integer getIsOpen() {
        return isOpen;
    }

    public void setIsOpen(Integer isOpen) {
        this.isOpen = isOpen;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getVisitorCount() {
        return visitorCount;
    }

    public void setVisitorCount(Integer visitorCount) {
        this.visitorCount = visitorCount;
    }

    public Double getCrowdIndex() {
        return crowdIndex;
    }

    public void setCrowdIndex(Double crowdIndex) {
        this.crowdIndex = crowdIndex;
    }

    public Integer getCrowdLevelIndex() {
        return crowdLevelIndex;
    }

    public void setCrowdLevelIndex(Integer crowdLevelIndex) {
        this.crowdLevelIndex = crowdLevelIndex;
    }

    public String getCrowdLevel() {
        return crowdLevel;
    }

    public void setCrowdLevel(String crowdLevel) {
        this.crowdLevel = crowdLevel;
    }

    public String getDataQuality() {
        return dataQuality;
    }

    public void setDataQuality(String dataQuality) {
        this.dataQuality = dataQuality;
    }

    public boolean getDataAvailable() {
        return dataAvailable;
    }

    public void setDataAvailable(boolean dataAvailable) {
        this.dataAvailable = dataAvailable;
    }

    public String getDataSource() {
        return dataSource;
    }

    public void setDataSource(String dataSource) {
        this.dataSource = dataSource;
    }

    public String getScenarioId() {
        return scenarioId;
    }

    public void setScenarioId(String scenarioId) {
        this.scenarioId = scenarioId;
    }

    public Integer getScenarioRevision() {
        return scenarioRevision;
    }

    public void setScenarioRevision(Integer scenarioRevision) {
        this.scenarioRevision = scenarioRevision;
    }

    public String getRecordTime() {
        return recordTime;
    }

    public void setRecordTime(String recordTime) {
        this.recordTime = recordTime;
    }
}
