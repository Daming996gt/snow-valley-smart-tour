package com.snowvalley.vo;

import java.util.ArrayList;
import java.util.List;

/**
 * 游客首页客流概况。totalVisitors 只表示“当前场景的区域人数合计”，
 * 且仅在开放区域覆盖完整、快照时间一致时返回；任何情况下都不是累计入园人数。
 */
public class CrowdSummaryVO {

    private String scenarioId;
    private String dataSource;
    private Integer scenarioRevision;
    private String computedAt;
    private String scope;
    private String snapshotTime;
    private Integer totalVisitors;
    private boolean totalVisitorsAvailable;
    private String totalVisitorsLabel;
    private Double avgCrowdIndex;
    private Double maxCrowdIndex;
    private Integer crowdedAreaCount;
    private String level;
    private boolean dataAvailable;
    private boolean snapshotConsistent;
    private List<String> missingAreas = new ArrayList<>();
    private String note;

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
    public Integer getTotalVisitors() { return totalVisitors; }
    public void setTotalVisitors(Integer totalVisitors) { this.totalVisitors = totalVisitors; }
    public boolean getTotalVisitorsAvailable() { return totalVisitorsAvailable; }
    public void setTotalVisitorsAvailable(boolean totalVisitorsAvailable) {
        this.totalVisitorsAvailable = totalVisitorsAvailable;
    }
    public String getTotalVisitorsLabel() { return totalVisitorsLabel; }
    public void setTotalVisitorsLabel(String totalVisitorsLabel) {
        this.totalVisitorsLabel = totalVisitorsLabel;
    }
    public Double getAvgCrowdIndex() { return avgCrowdIndex; }
    public void setAvgCrowdIndex(Double avgCrowdIndex) { this.avgCrowdIndex = avgCrowdIndex; }
    public Double getMaxCrowdIndex() { return maxCrowdIndex; }
    public void setMaxCrowdIndex(Double maxCrowdIndex) { this.maxCrowdIndex = maxCrowdIndex; }
    public Integer getCrowdedAreaCount() { return crowdedAreaCount; }
    public void setCrowdedAreaCount(Integer crowdedAreaCount) { this.crowdedAreaCount = crowdedAreaCount; }
    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
    public boolean getDataAvailable() { return dataAvailable; }
    public void setDataAvailable(boolean dataAvailable) { this.dataAvailable = dataAvailable; }
    public boolean getSnapshotConsistent() { return snapshotConsistent; }
    public void setSnapshotConsistent(boolean snapshotConsistent) {
        this.snapshotConsistent = snapshotConsistent;
    }
    public List<String> getMissingAreas() { return missingAreas; }
    public void setMissingAreas(List<String> missingAreas) { this.missingAreas = missingAreas; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
