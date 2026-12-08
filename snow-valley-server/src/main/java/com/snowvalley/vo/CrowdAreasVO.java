package com.snowvalley.vo;

import java.util.ArrayList;
import java.util.List;

/**
 * 区域客流集合（热力图数据）。
 */
public class CrowdAreasVO {

    private String scenarioId;
    private String dataSource;
    private Integer scenarioRevision;
    private String snapshotTime;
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
    public boolean getDataAvailable() { return dataAvailable; }
    public void setDataAvailable(boolean dataAvailable) { this.dataAvailable = dataAvailable; }
    public List<CrowdAreaVO> getAreas() { return areas; }
    public void setAreas(List<CrowdAreaVO> areas) { this.areas = areas; }
    public List<String> getNotes() { return notes; }
    public void setNotes(List<String> notes) { this.notes = notes; }
}
