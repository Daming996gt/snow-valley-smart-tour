package com.snowvalley.algorithm.cost;

/**
 * 参与路线计算的项目快照。等待时间缺失时保留 null，不伪造为 0；
 * 成本计算会把它计入 unknownWaitAttractionIds 并按 0 分钟参与计算。
 */
public record RouteAttraction(String id, String name, String areaCode, Integer waitMinutes) {

    public RouteAttraction {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("项目 ID 不能为空");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("项目名称不能为空");
        }
        if (areaCode == null || areaCode.isBlank()) {
            throw new IllegalArgumentException("项目所在区域不能为空");
        }
        if (waitMinutes != null && waitMinutes < 0) {
            throw new IllegalArgumentException("项目等待时间不能为负数: " + id);
        }
    }

    public boolean waitKnown() {
        return waitMinutes != null;
    }
}
