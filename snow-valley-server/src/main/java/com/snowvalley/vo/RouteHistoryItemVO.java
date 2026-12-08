package com.snowvalley.vo;

import java.math.BigDecimal;

/**
 * 历史路线列表项。scenarioId / dataSource / crowdCost / 版本字段为
 * [工程补充]，用于在列表层直接展示保存时的场景与来源。
 */
public class RouteHistoryItemVO {

    private String id;
    private String routeName;
    private String preference;
    private Integer totalWaitMinutes;
    private Integer totalWalkMinutes;
    private BigDecimal totalCost;
    private String startAreaId;
    private Integer maxDuration;
    private String computedAt;
    private String createdAt;

    private BigDecimal crowdCost;
    private String scenarioId;
    private String dataSource;
    private String algorithmVersion;
    private String graphVersion;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getRouteName() { return routeName; }
    public void setRouteName(String routeName) { this.routeName = routeName; }
    public String getPreference() { return preference; }
    public void setPreference(String preference) { this.preference = preference; }
    public Integer getTotalWaitMinutes() { return totalWaitMinutes; }
    public void setTotalWaitMinutes(Integer totalWaitMinutes) {
        this.totalWaitMinutes = totalWaitMinutes;
    }
    public Integer getTotalWalkMinutes() { return totalWalkMinutes; }
    public void setTotalWalkMinutes(Integer totalWalkMinutes) {
        this.totalWalkMinutes = totalWalkMinutes;
    }
    public BigDecimal getTotalCost() { return totalCost; }
    public void setTotalCost(BigDecimal totalCost) { this.totalCost = totalCost; }
    public String getStartAreaId() { return startAreaId; }
    public void setStartAreaId(String startAreaId) { this.startAreaId = startAreaId; }
    public Integer getMaxDuration() { return maxDuration; }
    public void setMaxDuration(Integer maxDuration) { this.maxDuration = maxDuration; }
    public String getComputedAt() { return computedAt; }
    public void setComputedAt(String computedAt) { this.computedAt = computedAt; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    public BigDecimal getCrowdCost() { return crowdCost; }
    public void setCrowdCost(BigDecimal crowdCost) { this.crowdCost = crowdCost; }
    public String getScenarioId() { return scenarioId; }
    public void setScenarioId(String scenarioId) { this.scenarioId = scenarioId; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public String getAlgorithmVersion() { return algorithmVersion; }
    public void setAlgorithmVersion(String algorithmVersion) { this.algorithmVersion = algorithmVersion; }
    public String getGraphVersion() { return graphVersion; }
    public void setGraphVersion(String graphVersion) { this.graphVersion = graphVersion; }
}
