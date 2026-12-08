package com.snowvalley.vo;

import java.util.ArrayList;
import java.util.List;

/**
 * 全园当前客流快照。totalVisitors 为已知区域人数合计，不是累计入园人数。
 */
public class CrowdCurrentVO {

    private String scenarioId;
    private String dataSource;
    private Integer scenarioRevision;
    private String snapshotTime;
    private Integer totalVisitors;
    private boolean dataAvailable;
    private List<CrowdAreaVO> areas = new ArrayList<>();
    private List<String> notes = new ArrayList<>();

    public String getScenarioId() { return scenarioId; }
    public void setScenarioId(String scenarioId) { this.scenarioId = scenarioId; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public Integer getScenarioRevision() { return scenarioRevision; }
    public void setScenarioRevision(Integer scenarioRevision) { this.scenarioRevision = scenarioRevision; }
    public String getSnapshotTime() { return snapshotTime; }
    public void setSnapshotTime(String snapshotTime) { this.snapshotTime = snapshotTime; }
    public Integer getTotalVisitors() { return totalVisitors; }
    public void setTotalVisitors(Integer totalVisitors) { this.totalVisitors = totalVisitors; }
    public boolean getDataAvailable() { return dataAvailable; }
    public void setDataAvailable(boolean dataAvailable) { this.dataAvailable = dataAvailable; }
    public List<CrowdAreaVO> getAreas() { return areas; }
    public void setAreas(List<CrowdAreaVO> areas) { this.areas = areas; }
    public List<String> getNotes() { return notes; }
    public void setNotes(List<String> notes) { this.notes = notes; }
}
