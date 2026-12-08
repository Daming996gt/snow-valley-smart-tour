package com.snowvalley.algorithm.graph;

/**
 * 路网边。边权单位固定为分钟，禁止在算法内换算为米。
 * {@code bidirectional} 必须由配置显式声明，不在代码中推断。
 */
public record AreaEdge(String from,
                       String to,
                       int minutes,
                       boolean bidirectional,
                       boolean demoAssumption,
                       String note) {

    public AreaEdge {
        if (from == null || from.isBlank() || to == null || to.isBlank()) {
            throw new IllegalArgumentException("边的起点和终点不能为空");
        }
        if (minutes <= 0) {
            throw new IllegalArgumentException("边权必须为正整数分钟: " + from + " -> " + to);
        }
    }

    public AreaEdge reversed() {
        return new AreaEdge(to, from, minutes, bidirectional, demoAssumption, note);
    }
}
