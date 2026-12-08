package com.snowvalley.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 场景切换请求。只切换生效场景与来源，不删除历史记录。
 */
public class ScenarioSwitchRequest {

    @NotBlank(message = "scenarioId 不能为空")
    @Pattern(regexp = "^(NORMAL|WEEKEND_PEAK|HOLIDAY_JAM)$",
            message = "scenarioId 只能是 NORMAL、WEEKEND_PEAK 或 HOLIDAY_JAM")
    private String scenarioId;

    @NotBlank(message = "dataSource 不能为空")
    @Pattern(regexp = "^(MOCK|MANUAL)$", message = "第一版只支持切换 MOCK 或 MANUAL 来源")
    private String dataSource;

    public String getScenarioId() { return scenarioId; }
    public void setScenarioId(String scenarioId) { this.scenarioId = scenarioId; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
}
