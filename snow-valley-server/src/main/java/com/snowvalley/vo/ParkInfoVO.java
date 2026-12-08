package com.snowvalley.vo;

/**
 * 园区公开信息。
 */
public class ParkInfoVO {

    private String id;
    private String parkName;
    private String description;
    private String coverUrl;
    private Integer openStatus;
    private String currentScenarioId;
    private String currentDataSource;
    private String mapConfigVersion;
    private Integer scenarioRevision;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getParkName() {
        return parkName;
    }

    public void setParkName(String parkName) {
        this.parkName = parkName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }

    public Integer getOpenStatus() {
        return openStatus;
    }

    public void setOpenStatus(Integer openStatus) {
        this.openStatus = openStatus;
    }

    public String getCurrentScenarioId() {
        return currentScenarioId;
    }

    public void setCurrentScenarioId(String currentScenarioId) {
        this.currentScenarioId = currentScenarioId;
    }

    public String getCurrentDataSource() {
        return currentDataSource;
    }

    public void setCurrentDataSource(String currentDataSource) {
        this.currentDataSource = currentDataSource;
    }

    public String getMapConfigVersion() {
        return mapConfigVersion;
    }

    public void setMapConfigVersion(String mapConfigVersion) {
        this.mapConfigVersion = mapConfigVersion;
    }

    public Integer getScenarioRevision() {
        return scenarioRevision;
    }

    public void setScenarioRevision(Integer scenarioRevision) {
        this.scenarioRevision = scenarioRevision;
    }
}
