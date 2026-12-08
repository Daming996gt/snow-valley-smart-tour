package com.snowvalley.vo;

import java.util.ArrayList;
import java.util.List;

/**
 * 管理端驾驶舱。所有指标都来自当前场景/来源的批量查询，
 * 区域人数合计仅在开放区域覆盖完整且快照时间一致时返回。
 */
public class DashboardVO {

    private String scenarioId;
    private String dataSource;
    private Integer scenarioRevision;
    private String computedAt;
    private String scope;
    private String snapshotTime;
    private List<String> missingAreas = new ArrayList<>();
    private Kpi kpi;
    private CrowdDistribution crowdDistribution;
    private List<AreaRankingItem> areaRanking = new ArrayList<>();
    private List<WaitRankingItem> waitRanking = new ArrayList<>();
    private List<CrowdTrendPointVO> crowdTrend = new ArrayList<>();
    private WarningSummary warningSummary;
    private List<WarningVO> warnings = new ArrayList<>();
    private List<String> notes = new ArrayList<>();

    public String getScenarioId() { return scenarioId; }
    public void setScenarioId(String scenarioId) { this.scenarioId = scenarioId; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public Integer getScenarioRevision() { return scenarioRevision; }
    public void setScenarioRevision(Integer scenarioRevision) { this.scenarioRevision = scenarioRevision; }
    public String getComputedAt() { return computedAt; }
    public void setComputedAt(String computedAt) { this.computedAt = computedAt; }
    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }
    public String getSnapshotTime() { return snapshotTime; }
    public void setSnapshotTime(String snapshotTime) { this.snapshotTime = snapshotTime; }
    public List<String> getMissingAreas() { return missingAreas; }
    public void setMissingAreas(List<String> missingAreas) { this.missingAreas = missingAreas; }
    public Kpi getKpi() { return kpi; }
    public void setKpi(Kpi kpi) { this.kpi = kpi; }
    public CrowdDistribution getCrowdDistribution() { return crowdDistribution; }
    public void setCrowdDistribution(CrowdDistribution crowdDistribution) {
        this.crowdDistribution = crowdDistribution;
    }
    public List<AreaRankingItem> getAreaRanking() { return areaRanking; }
    public void setAreaRanking(List<AreaRankingItem> areaRanking) { this.areaRanking = areaRanking; }
    public List<WaitRankingItem> getWaitRanking() { return waitRanking; }
    public void setWaitRanking(List<WaitRankingItem> waitRanking) { this.waitRanking = waitRanking; }
    public List<CrowdTrendPointVO> getCrowdTrend() { return crowdTrend; }
    public void setCrowdTrend(List<CrowdTrendPointVO> crowdTrend) { this.crowdTrend = crowdTrend; }
    public WarningSummary getWarningSummary() { return warningSummary; }
    public void setWarningSummary(WarningSummary warningSummary) { this.warningSummary = warningSummary; }
    public List<WarningVO> getWarnings() { return warnings; }
    public void setWarnings(List<WarningVO> warnings) { this.warnings = warnings; }
    public List<String> getNotes() { return notes; }
    public void setNotes(List<String> notes) { this.notes = notes; }

    /** 驾驶舱 KPI。todayVisitors 首版无入园事件数据，固定为 null。 */
    public static class Kpi {
        private Integer totalVisitors;
        private String totalVisitorsLabel;
        private Double avgCrowdIndex;
        private Integer crowdedAreaCount;
        private Integer openAttractionCount;
        private Double avgWaitMinutes;
        private Integer activeWarningCount;
        private Integer todayWarningCount;
        private Integer todayVisitors;

        public Integer getTotalVisitors() { return totalVisitors; }
        public void setTotalVisitors(Integer totalVisitors) { this.totalVisitors = totalVisitors; }
        public String getTotalVisitorsLabel() { return totalVisitorsLabel; }
        public void setTotalVisitorsLabel(String totalVisitorsLabel) {
            this.totalVisitorsLabel = totalVisitorsLabel;
        }
        public Double getAvgCrowdIndex() { return avgCrowdIndex; }
        public void setAvgCrowdIndex(Double avgCrowdIndex) { this.avgCrowdIndex = avgCrowdIndex; }
        public Integer getCrowdedAreaCount() { return crowdedAreaCount; }
        public void setCrowdedAreaCount(Integer crowdedAreaCount) {
            this.crowdedAreaCount = crowdedAreaCount;
        }
        public Integer getOpenAttractionCount() { return openAttractionCount; }
        public void setOpenAttractionCount(Integer openAttractionCount) {
            this.openAttractionCount = openAttractionCount;
        }
        public Double getAvgWaitMinutes() { return avgWaitMinutes; }
        public void setAvgWaitMinutes(Double avgWaitMinutes) { this.avgWaitMinutes = avgWaitMinutes; }
        public Integer getActiveWarningCount() { return activeWarningCount; }
        public void setActiveWarningCount(Integer activeWarningCount) {
            this.activeWarningCount = activeWarningCount;
        }
        public Integer getTodayWarningCount() { return todayWarningCount; }
        public void setTodayWarningCount(Integer todayWarningCount) {
            this.todayWarningCount = todayWarningCount;
        }
        public Integer getTodayVisitors() { return todayVisitors; }
        public void setTodayVisitors(Integer todayVisitors) { this.todayVisitors = todayVisitors; }
    }

    /** 开放区域按客流等级的数量分布；unknown 为无当前记录的区域数。 */
    public static class CrowdDistribution {
        private int smooth;
        private int moderate;
        private int crowded;
        private int highlyCrowded;
        private int unknown;

        public int getSmooth() { return smooth; }
        public void setSmooth(int smooth) { this.smooth = smooth; }
        public int getModerate() { return moderate; }
        public void setModerate(int moderate) { this.moderate = moderate; }
        public int getCrowded() { return crowded; }
        public void setCrowded(int crowded) { this.crowded = crowded; }
        public int getHighlyCrowded() { return highlyCrowded; }
        public void setHighlyCrowded(int highlyCrowded) { this.highlyCrowded = highlyCrowded; }
        public int getUnknown() { return unknown; }
        public void setUnknown(int unknown) { this.unknown = unknown; }
    }

    /** 区域客流排行项：仅包含当前有有效记录的区域。 */
    public static class AreaRankingItem {
        private String areaId;
        private String areaName;
        private Integer visitorCount;
        private Double crowdIndex;
        private String crowdLevel;

        public String getAreaId() { return areaId; }
        public void setAreaId(String areaId) { this.areaId = areaId; }
        public String getAreaName() { return areaName; }
        public void setAreaName(String areaName) { this.areaName = areaName; }
        public Integer getVisitorCount() { return visitorCount; }
        public void setVisitorCount(Integer visitorCount) { this.visitorCount = visitorCount; }
        public Double getCrowdIndex() { return crowdIndex; }
        public void setCrowdIndex(Double crowdIndex) { this.crowdIndex = crowdIndex; }
        public String getCrowdLevel() { return crowdLevel; }
        public void setCrowdLevel(String crowdLevel) { this.crowdLevel = crowdLevel; }
    }

    /** 等待排行项：只包含开放项目中有等待记录的项目。 */
    public static class WaitRankingItem {
        private String attractionId;
        private String name;
        private Integer waitMinutes;

        public String getAttractionId() { return attractionId; }
        public void setAttractionId(String attractionId) { this.attractionId = attractionId; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public Integer getWaitMinutes() { return waitMinutes; }
        public void setWaitMinutes(Integer waitMinutes) { this.waitMinutes = waitMinutes; }
    }

    /** 当前有效预警（未恢复）的数量汇总。 */
    public static class WarningSummary {
        private int unhandled;
        private int yellow;
        private int red;

        public int getUnhandled() { return unhandled; }
        public void setUnhandled(int unhandled) { this.unhandled = unhandled; }
        public int getYellow() { return yellow; }
        public void setYellow(int yellow) { this.yellow = yellow; }
        public int getRed() { return red; }
        public void setRed(int red) { this.red = red; }
    }
}
