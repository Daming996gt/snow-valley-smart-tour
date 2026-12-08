package com.snowvalley.vo;

/**
 * 项目等待时间。无记录时 waitMinutes=null、dataQuality=UNKNOWN、dataAvailable=false。
 */
public class WaitTimeVO {

    private String attractionId;
    private Integer waitMinutes;
    private String dataQuality;
    private boolean dataAvailable;
    private String dataSource;
    private String scenarioId;
    private Integer scenarioRevision;
    private String recordTime;

    public String getAttractionId() { return attractionId; }
    public void setAttractionId(String attractionId) { this.attractionId = attractionId; }
    public Integer getWaitMinutes() { return waitMinutes; }
    public void setWaitMinutes(Integer waitMinutes) { this.waitMinutes = waitMinutes; }
    public String getDataQuality() { return dataQuality; }
    public void setDataQuality(String dataQuality) { this.dataQuality = dataQuality; }
    public boolean getDataAvailable() { return dataAvailable; }
    public void setDataAvailable(boolean dataAvailable) { this.dataAvailable = dataAvailable; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public String getScenarioId() { return scenarioId; }
    public void setScenarioId(String scenarioId) { this.scenarioId = scenarioId; }
    public Integer getScenarioRevision() { return scenarioRevision; }
    public void setScenarioRevision(Integer scenarioRevision) { this.scenarioRevision = scenarioRevision; }
    public String getRecordTime() { return recordTime; }
    public void setRecordTime(String recordTime) { this.recordTime = recordTime; }
}
