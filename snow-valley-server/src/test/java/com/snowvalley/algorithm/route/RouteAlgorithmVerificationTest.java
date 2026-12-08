package com.snowvalley.algorithm.route;

import com.snowvalley.algorithm.cost.CostBreakdown;
import com.snowvalley.algorithm.cost.RawRouteCost;
import com.snowvalley.algorithm.cost.RouteAttraction;
import com.snowvalley.algorithm.cost.RouteCostCalculator;
import com.snowvalley.algorithm.cost.RoutePreference;
import com.snowvalley.algorithm.cost.RouteSnapshot;
import com.snowvalley.algorithm.graph.AreaEdge;
import com.snowvalley.algorithm.graph.ParkGraph;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 步骤 24 算法对照测试。
 *
 * <p>用小图的全部排列做穷举，验证有界 DFS 在没有触发候选/节点/时间上限时，
 * 返回的可行路线集合与穷举完全一致；并固定“游客选择顺序”作为基准路线，
 * 在同一快照、同一路网与同一评价权重下与推荐路线比较。</p>
 */
class RouteAlgorithmVerificationTest {

    private final RouteCostCalculator calculator = new RouteCostCalculator();

    private static final RouteAttraction A1 = new RouteAttraction("1", "入口项目", "A1", 0);
    private static final RouteAttraction A2 = new RouteAttraction("2", "娱乐项目", "A2", 5);
    private static final RouteAttraction A3 = new RouteAttraction("3", "滑雪项目", "A3", 10);
    private static final RouteAttraction A4 = new RouteAttraction("4", "观景项目", "A4", 0);
    private static final RouteAttraction A5 = new RouteAttraction("5", "入口文创", "A1", 8);

    @Test
    void exhaustiveSearchMatchesSearcherForOneToFourAttractions() {
        RouteSearcher searcher = RouteSearcher.forTest(calculator, 100_000, 200_000, 10_000L);
        for (int n = 1; n <= 4; n++) {
            List<RouteAttraction> selected = List.of(A1, A2, A3, A4).subList(0, n);
            RouteSnapshot snapshot = snapshot(selected, normalCrowd());
            RouteSearchOutcome outcome = searcher.search(snapshot, selected, 500);

            Map<String, RawRouteCost> expected = bruteForce(snapshot, selected, 500);
            Map<String, RawRouteCost> actual = new LinkedHashMap<>();
            for (RouteSearchOutcome.CandidateRoute candidate : outcome.candidates()) {
                actual.put(key(candidate.order()), candidate.raw());
            }

            assertEquals(expected.keySet(), actual.keySet(), "n=" + n + " 的可行顺序集合应与穷举一致");
            assertEquals(expected.size(), outcome.candidates().size());
            int expectedMinimum = expected.values().stream()
                    .mapToInt(raw -> raw.totalWaitMinutes() + raw.totalWalkMinutes())
                    .min().orElseThrow();
            assertNotNull(outcome.minimumTotalMinutes());
            assertEquals(expectedMinimum, outcome.minimumTotalMinutes());
        }
    }

    @Test
    void sameSnapshotSearchIsDeterministic() {
        List<RouteAttraction> selected = List.of(A1, A2, A3, A4);
        RouteSnapshot snapshot = snapshot(selected, normalCrowd());
        RouteSearcher searcher = RouteSearcher.forTest(calculator, 100_000, 200_000, 10_000L);

        RouteSearchOutcome first = searcher.search(snapshot, selected, 500);
        RouteSearchOutcome second = searcher.search(snapshot, selected, 500);

        assertEquals(first.candidates().size(), second.candidates().size());
        for (int i = 0; i < first.candidates().size(); i++) {
            assertEquals(first.candidates().get(i).order(), second.candidates().get(i).order());
        }
    }

    @Test
    void reorderingKeepsStaticWaitIdenticalForEveryPermutation() {
        List<RouteAttraction> selected = List.of(A1, A2, A3, A4);
        RouteSnapshot snapshot = snapshot(selected, normalCrowd());
        Map<String, RawRouteCost> all = bruteForce(snapshot, selected, 500);

        assertFalse(all.isEmpty());
        for (RawRouteCost raw : all.values()) {
            assertEquals(15, raw.totalWaitMinutes(), "固定必选集合下总等待与顺序无关");
            assertTrue(raw.unknownWaitAttractionIds().isEmpty());
        }
    }

    @Test
    void sameAreaMoveIsZeroWalkAndUsesThatAreaExposure() {
        List<RouteAttraction> selected = List.of(A1, A5);
        RouteSnapshot snapshot = snapshot(selected, normalCrowd());
        RouteSearcher searcher = RouteSearcher.forTest(calculator, 100_000, 200_000, 10_000L);

        RouteSearchOutcome outcome = searcher.search(snapshot, selected, 500);

        assertEquals(2, outcome.candidates().size());
        for (RouteSearchOutcome.CandidateRoute candidate : outcome.candidates()) {
            assertEquals(0, candidate.raw().totalWalkMinutes());
            assertEquals(List.of("A1"), candidate.raw().areaSequence());
            assertEquals(0, new BigDecimal("40.00").compareTo(candidate.raw().crowdExposureIndex()));
        }
    }

    @Test
    void zeroWaitIsCountedAsZeroAndNotUnknown() {
        List<RouteAttraction> selected = List.of(A1, A4);
        RouteSnapshot snapshot = snapshot(selected, normalCrowd());
        RouteSearcher searcher = RouteSearcher.forTest(calculator, 100_000, 200_000, 10_000L);

        RouteSearchOutcome outcome = searcher.search(snapshot, selected, 500);

        assertEquals(2, outcome.candidates().size());
        for (RouteSearchOutcome.CandidateRoute candidate : outcome.candidates()) {
            assertEquals(0, candidate.raw().totalWaitMinutes());
            assertTrue(candidate.raw().unknownWaitAttractionIds().isEmpty());
        }
    }

    @Test
    void requiredCrowdedAttractionStaysInEveryCandidateAndIsFlagged() {
        Map<String, BigDecimal> crowd = normalCrowd();
        crowd.put("A2", new BigDecimal("100"));
        crowd.put("A3", new BigDecimal("95"));
        List<RouteAttraction> selected = List.of(A1, A2, A3);
        RouteSnapshot snapshot = snapshot(selected, crowd);
        RouteSearcher searcher = RouteSearcher.forTest(calculator, 100_000, 200_000, 10_000L);

        RouteSearchOutcome outcome = searcher.search(snapshot, selected, 500);

        assertEquals(6, outcome.candidates().size());
        for (RouteSearchOutcome.CandidateRoute candidate : outcome.candidates()) {
            assertTrue(candidate.order().contains("2"), "必选项目 2 不能被删除或跳过");
        }
        RawRouteCost raw = calculator.evaluateRaw(snapshot, List.of("1", "2", "3"));
        assertTrue(raw.highCrowdAreas().contains("A2"));
        assertTrue(raw.crowdExposureIndex().compareTo(new BigDecimal("80")) > 0);
    }

    /**
     * 基准路线固定为“游客选择顺序”（即请求中给出的顺序 3 → 2 → 1），不是 ID 升序。
     * 推荐路线为同一候选集上 BALANCED 权重的最低综合评分路线。
     * 即使基准更优也会如实输出，本样本中推荐在步行与综合成本上更优。
     */
    @Test
    void baselineInputOrderIsComparedWithRecommendedUnderSameSnapshotAndWeights() {
        List<RouteAttraction> snapshotAttractions = List.of(A1, A2, A3);
        List<String> inputOrder = List.of("3", "2", "1");
        RouteSnapshot snapshot = snapshot(snapshotAttractions, normalCrowd());
        RouteSearcher searcher = RouteSearcher.forTest(calculator, 100_000, 200_000, 10_000L);

        RouteSearchOutcome outcome = searcher.search(snapshot, snapshotAttractions, 500);
        int waitReference = outcome.candidates().stream()
                .mapToInt(candidate -> candidate.raw().totalWaitMinutes()).max().orElse(0);
        int walkReference = outcome.candidates().stream()
                .mapToInt(candidate -> candidate.raw().totalWalkMinutes()).max().orElse(0);

        CostBreakdown baseline = calculator.normalize(RoutePreference.BALANCED,
                calculator.evaluateRaw(snapshot, inputOrder), waitReference, walkReference);

        Scored best = null;
        for (RouteSearchOutcome.CandidateRoute candidate : outcome.candidates()) {
            CostBreakdown breakdown = calculator.normalize(RoutePreference.BALANCED,
                    candidate.raw(), waitReference, walkReference);
            Scored scored = new Scored(candidate.order(), breakdown);
            if (best == null || compare(scored, best) < 0) {
                best = scored;
            }
        }
        assertNotNull(best);

        assertEquals(baseline.raw().totalWaitMinutes(), best.breakdown().raw().totalWaitMinutes(),
                "重排不改变静态等待总和");
        assertTrue(best.breakdown().totalCost().compareTo(baseline.totalCost()) <= 0,
                "推荐路线在同一候选集上不应比基准更差");

        System.out.println("STEP24_BASELINE inputOrder=" + String.join(">", inputOrder)
                + " wait=" + baseline.raw().totalWaitMinutes()
                + " walk=" + baseline.raw().totalWalkMinutes()
                + " exposureIndex=" + baseline.raw().crowdExposureIndex()
                + " wNorm=" + baseline.wNorm()
                + " cost=" + baseline.totalCost());
        System.out.println("STEP24_RECOMMENDED order=" + String.join(">", best.order())
                + " wait=" + best.breakdown().raw().totalWaitMinutes()
                + " walk=" + best.breakdown().raw().totalWalkMinutes()
                + " exposureIndex=" + best.breakdown().raw().crowdExposureIndex()
                + " wNorm=" + best.breakdown().wNorm()
                + " cost=" + best.breakdown().totalCost()
                + " waitReference=" + waitReference + " walkReference=" + walkReference);
    }

    private Map<String, RawRouteCost> bruteForce(RouteSnapshot snapshot,
                                                 List<RouteAttraction> selected,
                                                 int maxDuration) {
        List<List<String>> orders = new ArrayList<>();
        permute(new ArrayList<>(selected), new ArrayList<>(), new boolean[selected.size()], orders);
        Map<String, RawRouteCost> feasible = new LinkedHashMap<>();
        for (List<String> order : orders) {
            RawRouteCost raw = calculator.evaluateRaw(snapshot, order);
            if (raw.reachable() && raw.totalWalkMinutes() != null
                    && raw.totalWaitMinutes() + raw.totalWalkMinutes() <= maxDuration) {
                feasible.put(key(order), raw);
            }
        }
        return feasible;
    }

    private void permute(List<RouteAttraction> remaining, List<String> path,
                         boolean[] used, List<List<String>> output) {
        if (path.size() == remaining.size()) {
            output.add(new ArrayList<>(path));
            return;
        }
        for (int i = 0; i < remaining.size(); i++) {
            if (used[i]) {
                continue;
            }
            used[i] = true;
            path.add(remaining.get(i).id());
            permute(remaining, path, used, output);
            path.remove(path.size() - 1);
            used[i] = false;
        }
    }

    private int compare(Scored left, Scored right) {
        int compared = compareNullable(left.breakdown().totalCost(), right.breakdown().totalCost());
        if (compared != 0) {
            return compared;
        }
        compared = Integer.compare(left.breakdown().raw().totalWaitMinutes(),
                right.breakdown().raw().totalWaitMinutes());
        if (compared != 0) {
            return compared;
        }
        compared = Integer.compare(left.breakdown().raw().totalWalkMinutes(),
                right.breakdown().raw().totalWalkMinutes());
        if (compared != 0) {
            return compared;
        }
        compared = compareNullable(left.breakdown().wNorm(), right.breakdown().wNorm());
        if (compared != 0) {
            return compared;
        }
        return key(left.order()).compareTo(key(right.order()));
    }

    private static int compareNullable(BigDecimal left, BigDecimal right) {
        if (left == null && right == null) {
            return 0;
        }
        if (left == null) {
            return 1;
        }
        if (right == null) {
            return -1;
        }
        return left.compareTo(right);
    }

    private static String key(List<String> order) {
        return String.join("-", order);
    }

    private static RouteSnapshot snapshot(List<RouteAttraction> attractions,
                                          Map<String, BigDecimal> crowd) {
        Map<String, RouteAttraction> byId = new LinkedHashMap<>();
        for (RouteAttraction attraction : attractions) {
            byId.put(attraction.id(), attraction);
        }
        return new RouteSnapshot("NORMAL", "MOCK", "step24-test-graph", "2026-12-08 09:00:00",
                "A1", graph(), byId, crowd, List.of());
    }

    private static ParkGraph graph() {
        Map<String, String> names = new LinkedHashMap<>();
        names.put("A1", "入口区");
        names.put("A2", "娱乐区");
        names.put("A3", "滑雪区");
        names.put("A4", "观景区");
        return new ParkGraph("step24-test-graph", names, List.of(
                edge("A1", "A2", 2),
                edge("A2", "A3", 3),
                edge("A3", "A4", 2),
                edge("A1", "A4", 6)));
    }

    private static AreaEdge edge(String from, String to, int minutes) {
        return new AreaEdge(from, to, minutes, true, false, null);
    }

    private static Map<String, BigDecimal> normalCrowd() {
        Map<String, BigDecimal> crowd = new LinkedHashMap<>();
        crowd.put("A1", new BigDecimal("40"));
        crowd.put("A2", new BigDecimal("50"));
        crowd.put("A3", new BigDecimal("45"));
        crowd.put("A4", new BigDecimal("35"));
        return crowd;
    }

    private record Scored(List<String> order, CostBreakdown breakdown) {
    }
}
