package com.snowvalley.vo;

import java.util.ArrayList;
import java.util.List;

/**
 * 当前场景状态与各演示场景的数据完备性。
 */
public class ScenarioStateVO {

    private String currentScenarioId;
    private String currentDataSource;
    private Integer scenarioRevision;
    private String updatedAt;
    private List<AvailableScenarioVO> availableScenarios = new ArrayList<>();

    public String getCurrentScenarioId() { return currentScenarioId; }
    public void setCurrentScenarioId(String currentScenarioId) { this.currentScenarioId = currentScenarioId; }
    public String getCurrentDataSource() { return currentDataSource; }
    public void setCurrentDataSource(String currentDataSource) { this.currentDataSource = currentDataSource; }
    public Integer getScenarioRevision() { return scenarioRevision; }
    public void setScenarioRevision(Integer scenarioRevision) { this.scenarioRevision = scenarioRevision; }
    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
    public List<AvailableScenarioVO> getAvailableScenarios() { return availableScenarios; }
    public void setAvailableScenarios(List<AvailableScenarioVO> availableScenarios) {
        this.availableScenarios = availableScenarios;
    }

    public static class AvailableScenarioVO {

        private String scenarioId;
        private String name;
        private String description;
        private String dataSource;
        private Integer recordCount;
        private boolean ready;

        public String getScenarioId() { return scenarioId; }
        public void setScenarioId(String scenarioId) { this.scenarioId = scenarioId; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getDataSource() { return dataSource; }
        public void setDataSource(String dataSource) { this.dataSource = dataSource; }
        public Integer getRecordCount() { return recordCount; }
        public void setRecordCount(Integer recordCount) { this.recordCount = recordCount; }
        public boolean getReady() { return ready; }
        public void setReady(boolean ready) { this.ready = ready; }
    }
}
