package com.snowvalley.vo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 路线推荐结果。推荐接口只读，不写 route_record；
 * routes 为空时由控制器以 HTTP 200 + code=1002 返回。
 */
public class RouteRecommendResultVO {

    private List<RoutePlanVO> routes = new ArrayList<>();
    private String dataSource;
    private String scenarioId;
    private String computedAt;
    private String algorithmVersion;
    private String graphVersion;
    private Integer candidateCount;
    private Boolean searchLimitReached;
    private Boolean degraded;
    private List<String> degradationNotes = new ArrayList<>();
    private List<String> droppedDuplicateIds = new ArrayList<>();
    private Boolean deduplicated;
    private AlgorithmDebugVO algorithmDebug;

    public List<RoutePlanVO> getRoutes() { return routes; }
    public void setRoutes(List<RoutePlanVO> routes) { this.routes = routes; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public String getScenarioId() { return scenarioId; }
    public void setScenarioId(String scenarioId) { this.scenarioId = scenarioId; }
    public String getComputedAt() { return computedAt; }
    public void setComputedAt(String computedAt) { this.computedAt = computedAt; }
    public String getAlgorithmVersion() { return algorithmVersion; }
    public void setAlgorithmVersion(String algorithmVersion) { this.algorithmVersion = algorithmVersion; }
    public String getGraphVersion() { return graphVersion; }
    public void setGraphVersion(String graphVersion) { this.graphVersion = graphVersion; }
    public Integer getCandidateCount() { return candidateCount; }
    public void setCandidateCount(Integer candidateCount) { this.candidateCount = candidateCount; }
    public Boolean getSearchLimitReached() { return searchLimitReached; }
    public void setSearchLimitReached(Boolean searchLimitReached) {
        this.searchLimitReached = searchLimitReached;
    }
    public Boolean getDegraded() { return degraded; }
    public void setDegraded(Boolean degraded) { this.degraded = degraded; }
    public List<String> getDegradationNotes() { return degradationNotes; }
    public void setDegradationNotes(List<String> degradationNotes) {
        this.degradationNotes = degradationNotes;
    }
    public List<String> getDroppedDuplicateIds() { return droppedDuplicateIds; }
    public void setDroppedDuplicateIds(List<String> droppedDuplicateIds) {
        this.droppedDuplicateIds = droppedDuplicateIds;
    }
    public Boolean getDeduplicated() { return deduplicated; }
    public void setDeduplicated(Boolean deduplicated) { this.deduplicated = deduplicated; }
    public AlgorithmDebugVO getAlgorithmDebug() { return algorithmDebug; }
    public void setAlgorithmDebug(AlgorithmDebugVO algorithmDebug) {
        this.algorithmDebug = algorithmDebug;
    }

    /** 单条推荐方案。总等待/步行是分钟，归一化分项与总分是 0—1 评分。 */
    public static class RoutePlanVO {
        private String routeName;
        private String appliedPreference;
        private Integer totalWaitMinutes;
        private Integer totalWalkMinutes;
        private BigDecimal crowdCost;
        private BigDecimal totalCost;
        private String reason;
        private String budgetNote;
        /** [工程补充] 后端签名且有期限的保存凭据；保存时必须回传。 */
        private String saveToken;
        private List<RouteStopVO> attractions = new ArrayList<>();

        /** [工程补充] 原始拥挤指数 W（0—100）。 */
        private BigDecimal crowdExposureIndex;
        /** [工程补充] 本次使用的原版权重。 */
        private BigDecimal alpha;
        private BigDecimal beta;
        private BigDecimal gamma;
        /** [工程补充] 归一化分项与引用值。 */
        private BigDecimal tNorm;
        private BigDecimal dNorm;
        private BigDecimal wNorm;
        private Integer waitReferenceMinutes;
        private Integer walkReferenceMinutes;
        /** [工程补充] 含中间区域的完整区域序列，便于复核路径。 */
        private List<String> areaSequence = new ArrayList<>();

        public String getRouteName() { return routeName; }
        public void setRouteName(String routeName) { this.routeName = routeName; }
        public String getAppliedPreference() { return appliedPreference; }
        public void setAppliedPreference(String appliedPreference) {
            this.appliedPreference = appliedPreference;
        }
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
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public String getBudgetNote() { return budgetNote; }
        public void setBudgetNote(String budgetNote) { this.budgetNote = budgetNote; }
        public String getSaveToken() { return saveToken; }
        public void setSaveToken(String saveToken) { this.saveToken = saveToken; }
        public List<RouteStopVO> getAttractions() { return attractions; }
        public void setAttractions(List<RouteStopVO> attractions) { this.attractions = attractions; }
        public BigDecimal getCrowdExposureIndex() { return crowdExposureIndex; }
        public void setCrowdExposureIndex(BigDecimal crowdExposureIndex) {
            this.crowdExposureIndex = crowdExposureIndex;
        }
        public BigDecimal getAlpha() { return alpha; }
        public void setAlpha(BigDecimal alpha) { this.alpha = alpha; }
        public BigDecimal getBeta() { return beta; }
        public void setBeta(BigDecimal beta) { this.beta = beta; }
        public BigDecimal getGamma() { return gamma; }
        public void setGamma(BigDecimal gamma) { this.gamma = gamma; }
        public BigDecimal getTNorm() { return tNorm; }
        public void setTNorm(BigDecimal tNorm) { this.tNorm = tNorm; }
        public BigDecimal getDNorm() { return dNorm; }
        public void setDNorm(BigDecimal dNorm) { this.dNorm = dNorm; }
        public BigDecimal getWNorm() { return wNorm; }
        public void setWNorm(BigDecimal wNorm) { this.wNorm = wNorm; }
        public Integer getWaitReferenceMinutes() { return waitReferenceMinutes; }
        public void setWaitReferenceMinutes(Integer waitReferenceMinutes) {
            this.waitReferenceMinutes = waitReferenceMinutes;
        }
        public Integer getWalkReferenceMinutes() { return walkReferenceMinutes; }
        public void setWalkReferenceMinutes(Integer walkReferenceMinutes) {
            this.walkReferenceMinutes = walkReferenceMinutes;
        }
        public List<String> getAreaSequence() { return areaSequence; }
        public void setAreaSequence(List<String> areaSequence) { this.areaSequence = areaSequence; }
    }

    /** 推荐方案中的项目停留点。等待缺失保留 null，dataQuality=UNKNOWN。 */
    public static class RouteStopVO {
        private String id;
        private String name;
        private String areaId;
        private String areaCode;
        private String areaName;
        private Integer sequence;
        private Integer waitMinutes;
        private Double crowdIndex;
        private String crowdLevel;
        private Integer crowdLevelIndex;
        private Integer walkMinutesFromPrevious;
        private String dataQuality;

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
        public Double getCrowdIndex() { return crowdIndex; }
        public void setCrowdIndex(Double crowdIndex) { this.crowdIndex = crowdIndex; }
        public String getCrowdLevel() { return crowdLevel; }
        public void setCrowdLevel(String crowdLevel) { this.crowdLevel = crowdLevel; }
        public Integer getCrowdLevelIndex() { return crowdLevelIndex; }
        public void setCrowdLevelIndex(Integer crowdLevelIndex) {
            this.crowdLevelIndex = crowdLevelIndex;
        }
        public Integer getWalkMinutesFromPrevious() { return walkMinutesFromPrevious; }
        public void setWalkMinutesFromPrevious(Integer walkMinutesFromPrevious) {
            this.walkMinutesFromPrevious = walkMinutesFromPrevious;
        }
        public String getDataQuality() { return dataQuality; }
        public void setDataQuality(String dataQuality) { this.dataQuality = dataQuality; }
    }

    /** [工程补充] 算法调试摘要：不把截断搜索描述为全局最优。 */
    public static class AlgorithmDebugVO {
        private Integer candidateLimit;
        private Integer expandedNodes;
        private Integer evaluatedOrders;
        private Integer feasibleCandidates;
        private Integer minimumTotalMinutes;
        private Boolean candidateLimitReached;
        private Boolean nodeLimitReached;
        private Boolean timeLimitReached;
        private Boolean heuristicSeedEvaluated;
        private Boolean fallbackUsed;
        private Boolean deterministic;
        private Long queryMillis;
        private Long searchMillis;
        private Long scoreMillis;
        private Long totalMillis;
        private String serializationNote;

        public Integer getCandidateLimit() { return candidateLimit; }
        public void setCandidateLimit(Integer candidateLimit) { this.candidateLimit = candidateLimit; }
        public Integer getExpandedNodes() { return expandedNodes; }
        public void setExpandedNodes(Integer expandedNodes) { this.expandedNodes = expandedNodes; }
        public Integer getEvaluatedOrders() { return evaluatedOrders; }
        public void setEvaluatedOrders(Integer evaluatedOrders) { this.evaluatedOrders = evaluatedOrders; }
        public Integer getFeasibleCandidates() { return feasibleCandidates; }
        public void setFeasibleCandidates(Integer feasibleCandidates) {
            this.feasibleCandidates = feasibleCandidates;
        }
        public Integer getMinimumTotalMinutes() { return minimumTotalMinutes; }
        public void setMinimumTotalMinutes(Integer minimumTotalMinutes) {
            this.minimumTotalMinutes = minimumTotalMinutes;
        }
        public Boolean getCandidateLimitReached() { return candidateLimitReached; }
        public void setCandidateLimitReached(Boolean candidateLimitReached) {
            this.candidateLimitReached = candidateLimitReached;
        }
        public Boolean getNodeLimitReached() { return nodeLimitReached; }
        public void setNodeLimitReached(Boolean nodeLimitReached) {
            this.nodeLimitReached = nodeLimitReached;
        }
        public Boolean getTimeLimitReached() { return timeLimitReached; }
        public void setTimeLimitReached(Boolean timeLimitReached) {
            this.timeLimitReached = timeLimitReached;
        }
        public Boolean getHeuristicSeedEvaluated() { return heuristicSeedEvaluated; }
        public void setHeuristicSeedEvaluated(Boolean heuristicSeedEvaluated) {
            this.heuristicSeedEvaluated = heuristicSeedEvaluated;
        }
        public Boolean getFallbackUsed() { return fallbackUsed; }
        public void setFallbackUsed(Boolean fallbackUsed) { this.fallbackUsed = fallbackUsed; }
        public Boolean getDeterministic() { return deterministic; }
        public void setDeterministic(Boolean deterministic) { this.deterministic = deterministic; }
        public Long getQueryMillis() { return queryMillis; }
        public void setQueryMillis(Long queryMillis) { this.queryMillis = queryMillis; }
        public Long getSearchMillis() { return searchMillis; }
        public void setSearchMillis(Long searchMillis) { this.searchMillis = searchMillis; }
        public Long getScoreMillis() { return scoreMillis; }
        public void setScoreMillis(Long scoreMillis) { this.scoreMillis = scoreMillis; }
        public Long getTotalMillis() { return totalMillis; }
        public void setTotalMillis(Long totalMillis) { this.totalMillis = totalMillis; }
        public String getSerializationNote() { return serializationNote; }
        public void setSerializationNote(String serializationNote) {
            this.serializationNote = serializationNote;
        }
    }
}
