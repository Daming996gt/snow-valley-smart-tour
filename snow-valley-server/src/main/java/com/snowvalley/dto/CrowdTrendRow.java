package com.snowvalley.dto;

/**
 * 趋势聚合行：bucket 为小时或天；数值均为快照的平均/最大值，不做累计。
 */
public class CrowdTrendRow {

    private String bucket;
    private Double avgVisitors;
    private Double avgCrowdIndex;
    private Double maxCrowdIndex;

    public String getBucket() {
        return bucket;
    }

    public void setBucket(String bucket) {
        this.bucket = bucket;
    }

    public Double getAvgVisitors() {
        return avgVisitors;
    }

    public void setAvgVisitors(Double avgVisitors) {
        this.avgVisitors = avgVisitors;
    }

    public Double getAvgCrowdIndex() {
        return avgCrowdIndex;
    }

    public void setAvgCrowdIndex(Double avgCrowdIndex) {
        this.avgCrowdIndex = avgCrowdIndex;
    }

    public Double getMaxCrowdIndex() {
        return maxCrowdIndex;
    }

    public void setMaxCrowdIndex(Double maxCrowdIndex) {
        this.maxCrowdIndex = maxCrowdIndex;
    }
}
