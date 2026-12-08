package com.snowvalley.entity;

import java.time.LocalDateTime;

/**
 * 路线明细快照。attractionName / area* 为联表只读字段：
 * 项目与区域使用逻辑删除，物理行保留，因此失效项目仍能展示当时名称。
 */
public class RouteItem {

    private Long id;
    private Long routeId;
    private Long attractionId;
    private Integer sequence;
    private Integer waitMinutes;
    private String crowdLevel;
    private Integer walkMinutesFromPrevious;
    private String dataQuality;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    private String attractionName;
    private Long areaId;
    private String areaCode;
    private String areaName;
    private Integer attractionStatus;
    private Integer attractionDeleted;
    private Integer areaOpen;
    private Integer areaDeleted;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getRouteId() { return routeId; }
    public void setRouteId(Long routeId) { this.routeId = routeId; }
    public Long getAttractionId() { return attractionId; }
    public void setAttractionId(Long attractionId) { this.attractionId = attractionId; }
    public Integer getSequence() { return sequence; }
    public void setSequence(Integer sequence) { this.sequence = sequence; }
    public Integer getWaitMinutes() { return waitMinutes; }
    public void setWaitMinutes(Integer waitMinutes) { this.waitMinutes = waitMinutes; }
    public String getCrowdLevel() { return crowdLevel; }
    public void setCrowdLevel(String crowdLevel) { this.crowdLevel = crowdLevel; }
    public Integer getWalkMinutesFromPrevious() { return walkMinutesFromPrevious; }
    public void setWalkMinutesFromPrevious(Integer walkMinutesFromPrevious) {
        this.walkMinutesFromPrevious = walkMinutesFromPrevious;
    }
    public String getDataQuality() { return dataQuality; }
    public void setDataQuality(String dataQuality) { this.dataQuality = dataQuality; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
    public String getAttractionName() { return attractionName; }
    public void setAttractionName(String attractionName) { this.attractionName = attractionName; }
    public Long getAreaId() { return areaId; }
    public void setAreaId(Long areaId) { this.areaId = areaId; }
    public String getAreaCode() { return areaCode; }
    public void setAreaCode(String areaCode) { this.areaCode = areaCode; }
    public String getAreaName() { return areaName; }
    public void setAreaName(String areaName) { this.areaName = areaName; }
    public Integer getAttractionStatus() { return attractionStatus; }
    public void setAttractionStatus(Integer attractionStatus) { this.attractionStatus = attractionStatus; }
    public Integer getAttractionDeleted() { return attractionDeleted; }
    public void setAttractionDeleted(Integer attractionDeleted) {
        this.attractionDeleted = attractionDeleted;
    }
    public Integer getAreaOpen() { return areaOpen; }
    public void setAreaOpen(Integer areaOpen) { this.areaOpen = areaOpen; }
    public Integer getAreaDeleted() { return areaDeleted; }
    public void setAreaDeleted(Integer areaDeleted) { this.areaDeleted = areaDeleted; }
}
