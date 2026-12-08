package com.snowvalley.algorithm.cost;

import com.snowvalley.algorithm.graph.ParkGraph;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 一次推荐使用的唯一数据快照：项目、排队、客流、路网与场景/来源/版本一起冻结。
 * 候选顺序必须在同一份快照上计算，禁止中途换场景、换来源或换路网。
 */
public record RouteSnapshot(String scenarioId,
                            String dataSource,
                            String graphVersion,
                            String computedAt,
                            String startAreaCode,
                            ParkGraph graph,
                            Map<String, RouteAttraction> attractions,
                            Map<String, BigDecimal> crowdIndexByArea,
                            List<String> degradationNotes) {

    public RouteSnapshot {
        if (scenarioId == null || scenarioId.isBlank()) {
            throw new IllegalArgumentException("场景不能为空");
        }
        if (dataSource == null || dataSource.isBlank()) {
            throw new IllegalArgumentException("数据来源不能为空");
        }
        if (computedAt == null || computedAt.isBlank()) {
            throw new IllegalArgumentException("统计时间不能为空");
        }
        if (graph == null) {
            throw new IllegalArgumentException("路网不能为空");
        }
        if (graphVersion == null || !graphVersion.equals(graph.version())) {
            throw new IllegalArgumentException("路网版本与图模型不一致");
        }
        if (startAreaCode == null || !graph.hasArea(startAreaCode)) {
            throw new IllegalArgumentException("起点区域不在路网中: " + startAreaCode);
        }
        if (attractions == null) {
            throw new IllegalArgumentException("项目快照不能为空");
        }
        if (crowdIndexByArea == null) {
            throw new IllegalArgumentException("客流快照不能为空");
        }
        attractions = Map.copyOf(attractions);
        crowdIndexByArea = Map.copyOf(crowdIndexByArea);
        degradationNotes = degradationNotes == null ? List.of() : List.copyOf(degradationNotes);
    }
}
