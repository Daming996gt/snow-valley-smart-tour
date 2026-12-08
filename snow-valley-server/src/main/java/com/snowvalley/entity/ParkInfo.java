package com.snowvalley.entity;

import java.time.LocalDateTime;

/**
 * 园区信息实体，仅用于服务端查询，不直接对外返回。
 */
public class ParkInfo {

    private Long id;
    private String parkName;
    private String description;
    private String coverUrl;
    private Integer openStatus;
    private String currentScenarioId;
    private String currentDataSource;
    private Integer thresholdYellow;
    private Integer thresholdRed;
    private Integer scenarioRevision;
    private String mapConfigVersion;
    private String mapConfig;
    private Integer isDemo;
    private Integer deleted;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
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

    public Integer getThresholdYellow() {
        return thresholdYellow;
    }

    public void setThresholdYellow(Integer thresholdYellow) {
        this.thresholdYellow = thresholdYellow;
    }

    public Integer getThresholdRed() {
        return thresholdRed;
    }

    public void setThresholdRed(Integer thresholdRed) {
        this.thresholdRed = thresholdRed;
    }

    public Integer getScenarioRevision() {
        return scenarioRevision;
    }

    public void setScenarioRevision(Integer scenarioRevision) {
        this.scenarioRevision = scenarioRevision;
    }

    public String getMapConfigVersion() {
        return mapConfigVersion;
    }

    public void setMapConfigVersion(String mapConfigVersion) {
        this.mapConfigVersion = mapConfigVersion;
    }

    public String getMapConfig() {
        return mapConfig;
    }

    public void setMapConfig(String mapConfig) {
        this.mapConfig = mapConfig;
    }

    public Integer getIsDemo() {
        return isDemo;
    }

    public void setIsDemo(Integer isDemo) {
        this.isDemo = isDemo;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }
}
