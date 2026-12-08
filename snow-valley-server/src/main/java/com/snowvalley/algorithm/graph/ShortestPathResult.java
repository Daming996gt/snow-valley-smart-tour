package com.snowvalley.algorithm.graph;

import java.util.List;

/**
 * 最短路径结果。
 * {@code reachable=false} 时 {@code minutes=-1}，绝不把不可达表示为 0；
 * 同一区域返回 {@code reachable=true, minutes=0, areaSequence=[该区域]}。
 *
 * @param areaSequence 完整区域序列（含起点、终点与中间区域）
 * @param edgeMinutes  与 areaSequence 相邻节点一一对应的边权分钟
 */
public record ShortestPathResult(boolean reachable,
                                 int minutes,
                                 List<String> areaSequence,
                                 List<Integer> edgeMinutes) {

    public ShortestPathResult {
        areaSequence = List.copyOf(areaSequence);
        edgeMinutes = List.copyOf(edgeMinutes);
    }

    public static ShortestPathResult unreachable() {
        return new ShortestPathResult(false, -1, List.of(), List.of());
    }

    public static ShortestPathResult sameArea(String areaCode) {
        return new ShortestPathResult(true, 0, List.of(areaCode), List.of());
    }
}
