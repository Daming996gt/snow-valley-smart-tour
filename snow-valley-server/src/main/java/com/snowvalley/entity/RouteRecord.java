package com.snowvalley.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 已保存的路线快照。保存时由后端重新校验推荐凭据，
 * 所有算法数值以凭据中的签名快照为准，不信任前端提交值。
 */
public class RouteRecord {

    private Long id;
    private Long userId;
    private String routeName;
    private String preference;
    private Long startAreaId;
    private Integer maxDuration;
    private Integer totalWaitMinutes;
    private Integer totalWalkMinutes;
    private BigDecimal crowdCost;
    private BigDecimal totalCost;
    private LocalDateTime computedAt;
    private String algorithmVersion;
    private String graphVersion;
    private String scenarioId;
    private String dataSource;
    /** 推荐凭据指纹，同一用户重复保存同一凭据命中同一条记录。 */
    private String saveTokenHash;
    private Integer isDemo;
    private Integer deleted;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getRouteName() { return routeName; }
    public void setRouteName(String routeName) { this.routeName = routeName; }
    public String getPreference() { return preference; }
    public void setPreference(String preference) { this.preference = preference; }
    public Long getStartAreaId() { return startAreaId; }
    public void setStartAreaId(Long startAreaId) { this.startAreaId = startAreaId; }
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
    public LocalDateTime getComputedAt() { return computedAt; }
    public void setComputedAt(LocalDateTime computedAt) { this.computedAt = computedAt; }
    public String getAlgorithmVersion() { return algorithmVersion; }
    public void setAlgorithmVersion(String algorithmVersion) { this.algorithmVersion = algorithmVersion; }
    public String getGraphVersion() { return graphVersion; }
    public void setGraphVersion(String graphVersion) { this.graphVersion = graphVersion; }
    public String getScenarioId() { return scenarioId; }
    public void setScenarioId(String scenarioId) { this.scenarioId = scenarioId; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public String getSaveTokenHash() { return saveTokenHash; }
    public void setSaveTokenHash(String saveTokenHash) { this.saveTokenHash = saveTokenHash; }
    public Integer getIsDemo() { return isDemo; }
    public void setIsDemo(Integer isDemo) { this.isDemo = isDemo; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
}
