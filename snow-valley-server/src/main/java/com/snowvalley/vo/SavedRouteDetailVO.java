package com.snowvalley.vo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 已保存路线详情。所有数值来自保存时快照，不随当前数据变化。
 * available / unavailableReason 表示项目在“当前”是否仍可用（[工程补充]），
 * 不影响历史分钟与名称快照的展示。
 */
public class SavedRouteDetailVO {

    private String id;
    private String routeName;
    private String preference;
    private String startAreaId;
    private Integer maxDuration;
    private Integer totalWaitMinutes;
    private Integer totalWalkMinutes;
    private BigDecimal crowdCost;
    private BigDecimal totalCost;
    private String computedAt;
    private String createdAt;

    private String scenarioId;
    private String dataSource;
    private String algorithmVersion;
    private String graphVersion;

    private List<SavedRouteStopVO> attractions = new ArrayList<>();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getRouteName() { return routeName; }
    public void setRouteName(String routeName) { this.routeName = routeName; }
    public String getPreference() { return preference; }
    public void setPreference(String preference) { this.preference = preference; }
    public String getStartAreaId() { return startAreaId; }
    public void setStartAreaId(String startAreaId) { this.startAreaId = startAreaId; }
    public Integer getMaxDuration() { return maxDuration; }
    public void setMaxDuration(Integer maxDuration) { this.maxDuration = maxDuration; }
    public Integer getTotalWaitMinutes() { return totalWaitMinutes; }
    public void setTotalWaitMinutes(Integer totalWaitMinutes) {
        this.totalWaitMinutes = totalWaitMinutes;
    }
    public Integer getTotalWalkMinutes() { return totalWalkMinutes; }
    public void setTotalWalkMinutes(Integer totalWalkMinutes) {
        this.totalWalkMinutes = totalWalkMinutes;
    }
    public BigDecimal getCrowdCost() { return crowdCost; }
    public void setCrowdCost(BigDecimal crowdCost) { this.crowdCost = crowdCost; }
    public BigDecimal getTotalCost() { return totalCost; }
    public void setTotalCost(BigDecimal totalCost) { this.totalCost = totalCost; }
    public String getComputedAt() { return computedAt; }
    public void setComputedAt(String computedAt) { this.computedAt = computedAt; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    public String getScenarioId() { return scenarioId; }
    public void setScenarioId(String scenarioId) { this.scenarioId = scenarioId; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public String getAlgorithmVersion() { return algorithmVersion; }
    public void setAlgorithmVersion(String algorithmVersion) { this.algorithmVersion = algorithmVersion; }
    public String getGraphVersion() { return graphVersion; }
    public void setGraphVersion(String graphVersion) { this.graphVersion = graphVersion; }
    public List<SavedRouteStopVO> getAttractions() { return attractions; }
    public void setAttractions(List<SavedRouteStopVO> attractions) {
        this.attractions = attractions;
    }

    public static class SavedRouteStopVO {
        private String id;
        private String name;
        private String areaId;
        private String areaCode;
        private String areaName;
        private Integer sequence;
        private Integer waitMinutes;
        private String crowdLevel;
        private Integer walkMinutesFromPrevious;
        private String dataQuality;
        private Boolean available;
        private String unavailableReason;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getAreaId() { return areaId; }
        public void setAreaId(String areaId) { this.areaId = areaId; }
        public String getAreaCode() { return areaCode; }
        public void setAreaCode(String areaCode) { this.areaCode = areaCode; }
        public String getAreaName() { return areaName; }
        public void setAreaName(String areaName) { this.areaName = areaName; }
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
        public Boolean getAvailable() { return available; }
        public void setAvailable(Boolean available) { this.available = available; }
        public String getUnavailableReason() { return unavailableReason; }
        public void setUnavailableReason(String unavailableReason) {
            this.unavailableReason = unavailableReason;
        }
    }
}
