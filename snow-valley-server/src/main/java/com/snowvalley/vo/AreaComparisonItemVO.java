package com.snowvalley.vo;

/**
 * 区域对比项。口径与驾驶舱一致：当前场景 + 当前来源，指数为快照平均值。
 */
public class AreaComparisonItemVO {

    private String areaId;
    private String areaName;
    private Double avgVisitors;
    private Integer maxVisitors;
    private Double avgCrowdIndex;
    private Double maxCrowdIndex;
    private Integer crowdedRecordCount;

    public String getAreaId() { return areaId; }
    public void setAreaId(String areaId) { this.areaId = areaId; }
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
