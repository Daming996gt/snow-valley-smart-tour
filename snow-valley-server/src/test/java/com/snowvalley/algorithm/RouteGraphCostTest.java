package com.snowvalley.algorithm;

import com.snowvalley.algorithm.cost.CostBreakdown;
import com.snowvalley.algorithm.cost.RawRouteCost;
import com.snowvalley.algorithm.cost.RouteAttraction;
import com.snowvalley.algorithm.cost.RouteCostCalculator;
import com.snowvalley.algorithm.cost.RoutePreference;
import com.snowvalley.algorithm.cost.RouteSnapshot;
import com.snowvalley.algorithm.graph.AreaEdge;
import com.snowvalley.algorithm.graph.ParkGraph;
import com.snowvalley.algorithm.graph.ParkGraphLoader;
import com.snowvalley.algorithm.graph.ShortestPathResult;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RouteGraphCostTest {

    private final RouteCostCalculator calculator = new RouteCostCalculator();

    @Test
    void loadsVersionedGraphFromJson() {
        ParkGraphLoader loader = new ParkGraphLoader(
                JsonMapper.builder().build(), new ClassPathResource("config/park-graph-v1.json"));
        ParkGraph graph = loader.getGraph();

        assertEquals("park-graph-v1", graph.version());
        assertEquals(Set.of("R01", "R02", "R03", "R04", "R05", "R06"), graph.areaNames().keySet());
        assertEquals(8, graph.edges().size());
        assertEquals(16, graph.directedEdgeCount());
        assertTrue(graph.edges().stream().allMatch(AreaEdge::bidirectional));
        assertEquals(2, graph.edges().stream().filter(AreaEdge::demoAssumption).count());
        assertTrue(graph.edges().stream().filter(AreaEdge::demoAssumption)
                .allMatch(edge -> "R06".equals(edge.from()) || "R06".equals(edge.to())));
    }

    @Test
    void shortestPathKeepsCompleteAreaSequenceWithIntermediateAreas() {
        ParkGraph graph = demoGraph();

        ShortestPathResult toSki = graph.shortestPath("R01", "R03");
        assertTrue(toSki.reachable());
        assertEquals(10, toSki.minutes());
        assertEquals(List.of("R01", "R02", "R03"), toSki.areaSequence());
        assertEquals(List.of(3, 7), toSki.edgeMinutes());

        ShortestPathResult viaR05 = graph.shortestPath("R02", "R04");
        assertTrue(viaR05.reachable());
        assertEquals(7, viaR05.minutes());
        assertEquals(List.of("R02", "R05", "R04"), viaR05.areaSequence());
        assertEquals(List.of(4, 3), viaR05.edgeMinutes());
    }

    @Test
    void sameAreaIsZeroButUnreachableIsNotZero() {
        ParkGraph graph = demoGraph();
        ShortestPathResult same = graph.shortestPath("R02", "R02");
        assertTrue(same.reachable());
        assertEquals(0, same.minutes());
        assertEquals(List.of("R02"), same.areaSequence());

        Map<String, String> names = new LinkedHashMap<>();
        names.put("R01", "园区入口区");
        names.put("R02", "冰雪娱乐区");
        names.put("R99", "孤立区域");
        ParkGraph isolated = new ParkGraph("test-graph", names, List.of(edge("R01", "R02", 3)));

        ShortestPathResult unreachable = isolated.shortestPath("R01", "R99");
        assertFalse(unreachable.reachable());
        assertEquals(-1, unreachable.minutes());
        assertTrue(unreachable.areaSequence().isEmpty());

        RouteSnapshot snapshot = snapshot(isolated, "R01",
                List.of(new RouteAttraction("999", "孤立项目", "R99", 10)), normalCrowd());
        RawRouteCost raw = calculator.evaluateRaw(snapshot, List.of("999"));
        assertFalse(raw.reachable());
        assertNull(raw.totalWalkMinutes());
        assertNull(raw.crowdExposureIndex());
        assertEquals("R01", raw.unreachableFrom());
        assertEquals("R99", raw.unreachableTo());
    }

    @Test
    void sameAreaZeroWalkUsesThatAreaCrowdExposure() {
        RouteSnapshot snapshot = snapshot(demoGraph(), "R02",
                List.of(new RouteAttraction("103", "冰雪滑梯", "R02", 12)), normalCrowd());
        RawRouteCost raw = calculator.evaluateRaw(snapshot, List.of("103"));

        assertTrue(raw.reachable());
        assertEquals(12, raw.totalWaitMinutes());
        assertEquals(0, raw.totalWalkMinutes());
        assertEquals(List.of("R02"), raw.areaSequence());
        assertDecimal("50.00", raw.crowdExposureIndex());
        assertDecimal("0.50", raw.crowdCost());
    }

    @Test
    void crowdExposureIncludesIntermediateAreasAndHighCrowdBonusIsCapped() {
        RouteSnapshot normal = snapshot(demoGraph(), "R01",
                List.of(new RouteAttraction("105", "初级滑雪道", "R03", 15)), normalCrowd());
        RawRouteCost normalRaw = calculator.evaluateRaw(normal, List.of("105"));
        assertEquals(List.of("R01", "R02", "R03"), normalRaw.areaSequence());
        assertDecimal("44.25", normalRaw.crowdExposureIndex());
        assertTrue(normalRaw.highCrowdAreas().isEmpty());

        RouteSnapshot holiday = snapshot(demoGraph(), "R01",
                List.of(new RouteAttraction("105", "初级滑雪道", "R03", 15)), holidayCrowd());
        RawRouteCost holidayRaw = calculator.evaluateRaw(holiday, List.of("105"));
        assertEquals(List.of("R01", "R02", "R03"), holidayRaw.areaSequence());
        assertEquals(List.of("R02", "R03"), holidayRaw.highCrowdAreas());
        assertDecimal("100.00", holidayRaw.crowdExposureIndex());
        assertDecimal("1.00", holidayRaw.crowdCost());
    }

    @Test
    void reorderingKeepsStaticWaitUnchanged() {
        RouteSnapshot snapshot = snapshot(demoGraph(), "R01",
                List.of(a101, a103, a107), normalCrowd());

        RawRouteCost forward = calculator.evaluateRaw(snapshot, List.of("101", "103", "107"));
        RawRouteCost reverse = calculator.evaluateRaw(snapshot, List.of("107", "103", "101"));

        assertEquals(25, forward.totalWaitMinutes());
        assertEquals(25, reverse.totalWaitMinutes());
        assertEquals(10, forward.totalWalkMinutes());
        assertEquals(15, reverse.totalWalkMinutes());
        assertEquals(List.of("R01", "R02", "R05", "R04"), forward.areaSequence());
        assertEquals(List.of("R01", "R04", "R05", "R02", "R01"), reverse.areaSequence());
        assertDecimal("42.25", forward.crowdExposureIndex());
        assertDecimal("38.17", reverse.crowdExposureIndex());
    }

    @Test
    void normalizesOnSameCandidateSetAndKeepsMinutesSeparateFromScores() {
        RouteSnapshot snapshot = snapshot(demoGraph(), "R01",
                List.of(a101, a103, a107), normalCrowd());
        List<CostBreakdown> results = calculator.evaluate(snapshot,
                List.of(List.of("101", "103", "107"), List.of("107", "103", "101")),
                RoutePreference.BALANCED);

        CostBreakdown forward = results.get(0);
        CostBreakdown reverse = results.get(1);
        assertEquals(25, forward.waitReferenceMinutes());
        assertEquals(15, forward.walkReferenceMinutes());

        assertEquals(25, forward.raw().totalWaitMinutes());
        assertEquals(10, forward.raw().totalWalkMinutes());
        assertDecimal("1.00", forward.tNorm());
        assertDecimal("0.67", forward.dNorm());
        assertDecimal("0.42", forward.wNorm());
        assertDecimal("0.73", forward.totalCost());

        assertDecimal("1.00", reverse.tNorm());
        assertDecimal("1.00", reverse.dNorm());
        assertDecimal("0.38", reverse.wNorm());
        assertDecimal("0.81", reverse.totalCost());

        assertEquals(new BigDecimal("0.4"), forward.alpha());
        assertEquals(new BigDecimal("0.3"), forward.beta());
        assertEquals(new BigDecimal("0.3"), forward.gamma());
    }

    @Test
    void allZeroWaitsAndZeroReferencesDoNotDivideByZero() {
        RouteSnapshot snapshot = snapshot(demoGraph(), "R01",
                List.of(new RouteAttraction("101", "雪谷之门", "R01", 0)), normalCrowd());
        List<CostBreakdown> results = calculator.evaluate(snapshot,
                List.of(List.of("101")), RoutePreference.BALANCED);

        CostBreakdown result = results.get(0);
        assertEquals(0, result.waitReferenceMinutes());
        assertEquals(0, result.walkReferenceMinutes());
        assertDecimal("0.00", result.tNorm());
        assertDecimal("0.00", result.dNorm());
        assertDecimal("0.35", result.wNorm());
        assertDecimal("0.11", result.totalCost());
        assertDecimal("35.00", result.raw().crowdExposureIndex());
        assertNotNull(result.totalCost());
    }

    @Test
    void preferenceWeightsMatchOriginalFourGroups() {
        assertWeights(RoutePreference.BALANCED, "0.4", "0.3", "0.3");
        assertWeights(RoutePreference.LESS_QUEUE, "0.6", "0.1", "0.3");
        assertWeights(RoutePreference.LESS_WALK, "0.2", "0.6", "0.2");
        assertWeights(RoutePreference.AVOID_CROWD, "0.2", "0.2", "0.6");
    }

    private static void assertWeights(RoutePreference preference, String alpha, String beta, String gamma) {
        assertDecimal(alpha, preference.alpha());
        assertDecimal(beta, preference.beta());
        assertDecimal(gamma, preference.gamma());
        assertDecimal("1.00", preference.alpha().add(preference.beta()).add(preference.gamma()));
    }

    private static ParkGraph demoGraph() {
        return new ParkGraph("park-graph-v1", areaNames(), List.of(
                edge("R01", "R04", 5),
                edge("R01", "R02", 3),
                edge("R04", "R05", 3),
                edge("R02", "R05", 4),
                edge("R05", "R03", 6),
                edge("R02", "R03", 7),
                demoEdge("R01", "R06", 4),
                demoEdge("R05", "R06", 5)));
    }

    private static Map<String, String> areaNames() {
        Map<String, String> names = new LinkedHashMap<>();
        names.put("R01", "园区入口区");
        names.put("R02", "冰雪娱乐区");
        names.put("R03", "滑雪体验区");
        names.put("R04", "冰雕观赏区");
        names.put("R05", "亲子互动区");
        names.put("R06", "休息服务区");
        return names;
    }

    private static RouteSnapshot snapshot(ParkGraph graph, String startArea,
                                          List<RouteAttraction> attractions,
                                          Map<String, BigDecimal> crowd) {
        Map<String, RouteAttraction> byId = new LinkedHashMap<>();
        for (RouteAttraction attraction : attractions) {
            byId.put(attraction.id(), attraction);
        }
        return new RouteSnapshot("NORMAL", "MOCK", graph.version(), "2026-12-07 09:00:00",
                startArea, graph, byId, crowd, List.of());
    }

    private static AreaEdge edge(String from, String to, int minutes) {
        return new AreaEdge(from, to, minutes, true, false, null);
    }

    private static AreaEdge demoEdge(String from, String to, int minutes) {
        return new AreaEdge(from, to, minutes, true, true, "R06 连边为演示假设");
    }

    private static Map<String, BigDecimal> normalCrowd() {
        Map<String, BigDecimal> crowd = new LinkedHashMap<>();
        crowd.put("R01", bd("35"));
        crowd.put("R02", bd("50"));
        crowd.put("R03", bd("40"));
        crowd.put("R04", bd("25"));
        crowd.put("R05", bd("45"));
        crowd.put("R06", bd("30"));
        return crowd;
    }

    private static Map<String, BigDecimal> holidayCrowd() {
        Map<String, BigDecimal> crowd = new LinkedHashMap<>();
        crowd.put("R01", bd("65"));
        crowd.put("R02", bd("92"));
        crowd.put("R03", bd("85.33"));
        crowd.put("R04", bd("70"));
        crowd.put("R05", bd("88"));
        crowd.put("R06", bd("60"));
        return crowd;
    }

    private static final RouteAttraction a101 = new RouteAttraction("101", "雪谷之门", "R01", 5);
    private static final RouteAttraction a103 = new RouteAttraction("103", "冰雪滑梯", "R02", 12);
    private static final RouteAttraction a107 = new RouteAttraction("107", "冰雕长廊", "R04", 8);

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    private static void assertDecimal(String expected, BigDecimal actual) {
        assertNotNull(actual, "expected " + expected + " but actual was null");
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                "expected " + expected + " but was " + actual);
    }
}
