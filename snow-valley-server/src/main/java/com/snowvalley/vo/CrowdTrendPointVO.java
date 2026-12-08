package com.snowvalley.vo;

/**
 * 趋势聚合点。aggregation=AVG 表示对时间桶内的快照求平均，不是累计入园人数。
 */
public class CrowdTrendPointVO {

    private String bucket;
    private String areaId;
    private Double avgVisitors;
    private Double avgCrowdIndex;
    private Double maxCrowdIndex;
    private String aggregation;
    private String scenarioId;
    private String dataSource;
    private Integer scenarioRevision;

    public String getBucket() { return bucket; }
    public void setBucket(String bucket) { this.bucket = bucket; }
    public String getAreaId() { return areaId; }
    public void setAreaId(String areaId) { this.areaId = areaId; }
    public Double getAvgVisitors() { return avgVisitors; }
    public void setAvgVisitors(Double avgVisitors) { this.avgVisitors = avgVisitors; }
    public Double getAvgCrowdIndex() { return avgCrowdIndex; }
    public void setAvgCrowdIndex(Double avgCrowdIndex) { this.avgCrowdIndex = avgCrowdIndex; }
    public Double getMaxCrowdIndex() { return maxCrowdIndex; }
    public void setMaxCrowdIndex(Double maxCrowdIndex) { this.maxCrowdIndex = maxCrowdIndex; }
    public String getAggregation() { return aggregation; }
    public void setAggregation(String aggregation) { this.aggregation = aggregation; }
    public String getScenarioId() { return scenarioId; }
    public void setScenarioId(String scenarioId) { this.scenarioId = scenarioId; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public Integer getScenarioRevision() { return scenarioRevision; }
    public void setScenarioRevision(Integer scenarioRevision) { this.scenarioRevision = scenarioRevision; }
}
