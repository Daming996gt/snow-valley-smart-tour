package com.snowvalley.dto;

/**
 * 区域对比聚合行。只返回时间范围内有记录的区域，缺失区域不补 0。
 */
public class AreaComparisonRow {

    private Long areaId;
    private String areaName;
    private Double avgVisitors;
    private Integer maxVisitors;
    private Double avgCrowdIndex;
    private Double maxCrowdIndex;
    private Integer crowdedRecordCount;

    public Long getAreaId() { return areaId; }
    public void setAreaId(Long areaId) { this.areaId = areaId; }
    public String getAreaName() { return areaName; }
    public void setAreaName(String areaName) { this.areaName = areaName; }
    public Double getAvgVisitors() { return avgVisitors; }
    public void setAvgVisitors(Double avgVisitors) { this.avgVisitors = avgVisitors; }
    public Integer getMaxVisitors() { return maxVisitors; }
    public void setMaxVisitors(Integer maxVisitors) { this.maxVisitors = maxVisitors; }
    public Double getAvgCrowdIndex() { return avgCrowdIndex; }
    public void setAvgCrowdIndex(Double avgCrowdIndex) { this.avgCrowdIndex = avgCrowdIndex; }
    public Double getMaxCrowdIndex() { return maxCrowdIndex; }
    public void setMaxCrowdIndex(Double maxCrowdIndex) { this.maxCrowdIndex = maxCrowdIndex; }
    public Integer getCrowdedRecordCount() { return crowdedRecordCount; }
    public void setCrowdedRecordCount(Integer crowdedRecordCount) {
        this.crowdedRecordCount = crowdedRecordCount;
    }
}
