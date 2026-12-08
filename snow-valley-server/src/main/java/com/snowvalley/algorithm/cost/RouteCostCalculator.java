package com.snowvalley.algorithm.cost;

import com.snowvalley.algorithm.graph.ShortestPathResult;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 路线成本计算器（步骤 11 只做可独立验证的计算，不做候选搜索与排序展示）。
 *
 * <ul>
 *   <li>T：各必选项目静态等待之和（分钟）；缺失等待按 0 计并记录 unknownWaitAttractionIds。</li>
 *   <li>D：实际最短路径步行分钟之和；同区移动为 0，不可达返回 null 且 reachable=false。</li>
 *   <li>W：路线实际经过区域（含中间区域）按步行暴露时间加权平均 crowd_index；
 *       零步行时对经过的不同区域等权平均；高拥挤（>80）每个不同区域 +10，总加成封顶 +20，
 *       W 再封顶 100，保证 W_norm ∈ [0,1]。</li>
 *   <li>归一化：T_ref/D_ref 取同一候选集内可达路线的最大值，为 0 时该项记 0；W_norm = W / 100。</li>
 *   <li>四组 alpha/beta/gamma 固定使用原文 6.5 参数。</li>
 * </ul>
 */
@Component
public class RouteCostCalculator {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal HIGH_CROWD_THRESHOLD = new BigDecimal("80");
    private static final BigDecimal HIGH_CROWD_BONUS = new BigDecimal("10");
    private static final BigDecimal MAX_HIGH_CROWD_BONUS = new BigDecimal("20");
    private static final BigDecimal ZERO = new BigDecimal("0.00");

    public RawRouteCost evaluateRaw(RouteSnapshot snapshot, List<String> orderedAttractionIds) {
        Objects.requireNonNull(snapshot, "路线快照不能为空");
        Objects.requireNonNull(orderedAttractionIds, "项目顺序不能为空");

        List<String> areaSequence = new ArrayList<>();
        areaSequence.add(snapshot.startAreaCode());
        List<Integer> edgeMinutes = new ArrayList<>();
        List<String> unknownWaitIds = new ArrayList<>();
        Map<String, ShortestPathResult> pathCache = new HashMap<>();

        String currentArea = snapshot.startAreaCode();
        int totalWait = 0;
        for (String attractionId : orderedAttractionIds) {
            RouteAttraction attraction = snapshot.attractions().get(attractionId);
            if (attraction == null) {
                throw new IllegalArgumentException("项目快照中不存在 ID: " + attractionId);
            }
            if (!snapshot.graph().hasArea(attraction.areaCode())) {
                throw new IllegalArgumentException("项目所在区域不在路网中: " + attraction.areaCode());
            }
            if (attraction.waitMinutes() == null) {
                unknownWaitIds.add(attractionId);
            } else {
                totalWait += attraction.waitMinutes();
            }

            final String legFrom = currentArea;
            final String legTo = attraction.areaCode();
            ShortestPathResult path = pathCache.computeIfAbsent(
                    legFrom + "->" + legTo, key -> snapshot.graph().shortestPath(legFrom, legTo));
            if (!path.reachable()) {
                return new RawRouteCost(false, totalWait, null, null, null,
                        areaSequence, unknownWaitIds, List.of(), List.of(), legFrom, legTo);
            }
            for (int i = 1; i < path.areaSequence().size(); i++) {
                areaSequence.add(path.areaSequence().get(i));
            }
            edgeMinutes.addAll(path.edgeMinutes());
            currentArea = legTo;
        }

        if (areaSequence.size() != edgeMinutes.size() + 1) {
            throw new IllegalStateException("区域序列与边权序列不一致");
        }
        int totalWalk = edgeMinutes.stream().mapToInt(Integer::intValue).sum();
        CrowdExposure exposure = calculateCrowdExposure(snapshot, areaSequence, edgeMinutes);
        return new RawRouteCost(true, totalWait, totalWalk, exposure.exposure(), exposure.cost(),
                areaSequence, unknownWaitIds, exposure.unknownAreas(), exposure.highCrowdAreas(),
                null, null);
    }

    public List<CostBreakdown> evaluate(RouteSnapshot snapshot,
                                        List<List<String>> candidateOrders,
                                        RoutePreference preference) {
        Objects.requireNonNull(snapshot, "路线快照不能为空");
        Objects.requireNonNull(candidateOrders, "候选顺序不能为空");
        Objects.requireNonNull(preference, "偏好不能为空");

        List<RawRouteCost> raws = new ArrayList<>();
        for (List<String> order : candidateOrders) {
            raws.add(evaluateRaw(snapshot, order));
        }
        int waitReference = 0;
        int walkReference = 0;
        for (RawRouteCost raw : raws) {
            if (!raw.reachable()) {
                continue;
            }
            waitReference = Math.max(waitReference, raw.totalWaitMinutes());
            walkReference = Math.max(walkReference, raw.totalWalkMinutes());
        }

        List<CostBreakdown> result = new ArrayList<>();
        for (RawRouteCost raw : raws) {
            result.add(normalize(preference, raw, waitReference, walkReference));
        }
        return result;
    }

    public CostBreakdown normalize(RoutePreference preference, RawRouteCost raw,
                                   int waitReference, int walkReference) {
        if (!raw.reachable()) {
            return new CostBreakdown(preference.code(), preference.alpha(), preference.beta(),
                    preference.gamma(), raw, waitReference, walkReference, null, null, null, null);
        }

        BigDecimal tNorm = waitReference == 0 ? ZERO
                : BigDecimal.valueOf(raw.totalWaitMinutes())
                        .divide(BigDecimal.valueOf(waitReference), 2, RoundingMode.HALF_UP);
        BigDecimal dNorm = walkReference == 0 ? ZERO
                : BigDecimal.valueOf(raw.totalWalkMinutes())
                        .divide(BigDecimal.valueOf(walkReference), 2, RoundingMode.HALF_UP);
        BigDecimal wNorm = raw.crowdCost();
        BigDecimal totalCost = wNorm == null ? null
                : preference.alpha().multiply(tNorm)
                        .add(preference.beta().multiply(dNorm))
                        .add(preference.gamma().multiply(wNorm))
                        .setScale(2, RoundingMode.HALF_UP);
        return new CostBreakdown(preference.code(), preference.alpha(), preference.beta(),
                preference.gamma(), raw, waitReference, walkReference, tNorm, dNorm, wNorm, totalCost);
    }

    private CrowdExposure calculateCrowdExposure(RouteSnapshot snapshot,
                                                 List<String> areaSequence,
                                                 List<Integer> edgeMinutes) {
        Map<String, BigDecimal> weights = new LinkedHashMap<>();
        if (edgeMinutes.isEmpty()) {
            for (String area : new LinkedHashSet<>(areaSequence)) {
                weights.put(area, BigDecimal.ONE);
            }
        } else {
            BigDecimal two = BigDecimal.valueOf(2);
            for (int i = 0; i < edgeMinutes.size(); i++) {
                BigDecimal half = BigDecimal.valueOf(edgeMinutes.get(i)).divide(two);
                weights.merge(areaSequence.get(i), half, BigDecimal::add);
                weights.merge(areaSequence.get(i + 1), half, BigDecimal::add);
            }
        }

        BigDecimal knownWeight = BigDecimal.ZERO;
        BigDecimal weightedSum = BigDecimal.ZERO;
        List<String> unknownAreas = new ArrayList<>();
        List<String> highCrowdAreas = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> entry : weights.entrySet()) {
            BigDecimal crowdIndex = snapshot.crowdIndexByArea().get(entry.getKey());
            if (crowdIndex == null) {
                unknownAreas.add(entry.getKey());
                continue;
            }
            knownWeight = knownWeight.add(entry.getValue());
            weightedSum = weightedSum.add(entry.getValue().multiply(crowdIndex));
            if (crowdIndex.compareTo(HIGH_CROWD_THRESHOLD) > 0) {
                highCrowdAreas.add(entry.getKey());
            }
        }

        if (knownWeight.signum() == 0) {
            return new CrowdExposure(null, null, unknownAreas, highCrowdAreas);
        }

        BigDecimal exposure = weightedSum.divide(knownWeight, 2, RoundingMode.HALF_UP);
        BigDecimal bonus = HIGH_CROWD_BONUS.multiply(BigDecimal.valueOf(highCrowdAreas.size()))
                .min(MAX_HIGH_CROWD_BONUS);
        exposure = exposure.add(bonus).min(HUNDRED).setScale(2, RoundingMode.HALF_UP);
        BigDecimal cost = exposure.divide(HUNDRED, 2, RoundingMode.HALF_UP);
        return new CrowdExposure(exposure, cost, unknownAreas, highCrowdAreas);
    }

    private record CrowdExposure(BigDecimal exposure,
                                 BigDecimal cost,
                                 List<String> unknownAreas,
                                 List<String> highCrowdAreas) {
    }
}
