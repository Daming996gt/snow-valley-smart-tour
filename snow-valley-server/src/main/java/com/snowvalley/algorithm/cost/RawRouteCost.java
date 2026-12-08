package com.snowvalley.algorithm.cost;

import java.math.BigDecimal;
import java.util.List;

/**
 * 原始分项。分钟字段就是分钟，拥挤指数与评分字段就是 0—100/0—1 评分，两者不混用。
 * 不可达时 totalWalkMinutes、crowdExposureIndex、crowdCost 均为 null，绝不写成 0。
 */
public record RawRouteCost(boolean reachable,
                           int totalWaitMinutes,
                           Integer totalWalkMinutes,
                           BigDecimal crowdExposureIndex,
                           BigDecimal crowdCost,
                           List<String> areaSequence,
                           List<String> unknownWaitAttractionIds,
                           List<String> unknownCrowdAreas,
                           List<String> highCrowdAreas,
                           String unreachableFrom,
                           String unreachableTo) {

    public RawRouteCost {
        areaSequence = List.copyOf(areaSequence);
        unknownWaitAttractionIds = List.copyOf(unknownWaitAttractionIds);
        unknownCrowdAreas = List.copyOf(unknownCrowdAreas);
        highCrowdAreas = List.copyOf(highCrowdAreas);
    }
}
