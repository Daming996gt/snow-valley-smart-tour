package com.snowvalley.algorithm.route;

import com.snowvalley.algorithm.cost.RouteAttraction;
import com.snowvalley.algorithm.cost.RouteCostCalculator;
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

class RouteSearcherTest {

    private final RouteCostCalculator calculator = new RouteCostCalculator();

    @Test
    void capsCandidatesAtFiveThousandForEightAttractions() {
        ParkGraph graph = demoGraph();
        List<RouteAttraction> attractions = List.of(
                attraction("1", "R01", 0), attraction("2", "R02", 0),
                attraction("3", "R03", 0), attraction("4", "R04", 0),
                attraction("5", "R05", 0), attraction("6", "R06", 0),
                attraction("7", "R01", 0), attraction("8", "R02", 0));
        RouteSnapshot snapshot = snapshot(graph, attractions);
        RouteSearcher searcher = RouteSearcher.forTest(calculator, 5000, 60_000, 5_000L);

        RouteSearchOutcome outcome = searcher.search(snapshot, attractions, 480);

        assertEquals(5000, outcome.candidates().size());
        assertTrue(outcome.candidateLimitReached());
        assertFalse(outcome.timeLimitReached());
        assertTrue(outcome.expandedNodes() > 0);
    }

    @Test
    void timeBudgetTriggersDeterministicNearestNeighbourFallback() {
        ParkGraph graph = demoGraph();
        List<RouteAttraction> attractions = List.of(
                attraction("101", "R01", 5), attraction("103", "R02", 12));
        RouteSnapshot snapshot = snapshot(graph, attractions);
        RouteSearcher searcher = RouteSearcher.forTest(calculator, 5000, 60_000, 0L);

        RouteSearchOutcome outcome = searcher.search(snapshot, attractions, 180);

        assertTrue(outcome.timeLimitReached());
        assertTrue(outcome.fallbackUsed());
        assertEquals(1, outcome.candidates().size());
        assertNotNull(outcome.candidates().get(0).raw().totalWalkMinutes());
    }

    @Test
    void unreachableRouteDoesNotReturnFabricatedCandidate() {
        Map<String, String> names = new LinkedHashMap<>();
        names.put("R01", "园区入口区");
        names.put("R02", "冰雪娱乐区");
        names.put("R99", "孤立区域");
        ParkGraph isolated = new ParkGraph("test-graph", names, List.of(edge("R01", "R02", 3)));
        RouteAttraction remote = attraction("999", "R99", 5);
        RouteSnapshot snapshot = new RouteSnapshot("NORMAL", "MOCK", isolated.version(),
                "2026-12-07 09:00:00", "R01", isolated,
                Map.of(remote.id(), remote), crowd(names.keySet()), List.of());
        RouteSearcher searcher = RouteSearcher.forTest(calculator, 5000, 60_000, 5_000L);

        RouteSearchOutcome outcome = searcher.search(snapshot, List.of(remote), 180);

        assertTrue(outcome.candidates().isEmpty());
        assertFalse(outcome.fallbackUsed());
    }

    @Test
    void prunesRoutesOverBudgetAndReportsMinimum() {
        ParkGraph graph = demoGraph();
        List<RouteAttraction> attractions = List.of(
                attraction("103", "R02", 12), attraction("105", "R03", 15));
        RouteSnapshot snapshot = snapshot(graph, attractions);
        RouteSearcher searcher = RouteSearcher.forTest(calculator, 5000, 60_000, 5_000L);

        RouteSearchOutcome outcome = searcher.search(snapshot, attractions, 30);

        assertTrue(outcome.candidates().isEmpty());
        assertNotNull(outcome.minimumTotalMinutes());
        assertTrue(outcome.minimumTotalMinutes() > 30);
    }

    @Test
    void sameSnapshotSearchIsDeterministic() {
        ParkGraph graph = demoGraph();
        List<RouteAttraction> attractions = List.of(
                attraction("101", "R01", 5), attraction("103", "R02", 12),
                attraction("107", "R04", 8));
        RouteSnapshot snapshot = snapshot(graph, attractions);
        RouteSearcher searcher = RouteSearcher.forTest(calculator, 5000, 60_000, 5_000L);

        RouteSearchOutcome first = searcher.search(snapshot, attractions, 180);
        RouteSearchOutcome second = searcher.search(snapshot, attractions, 180);

        assertEquals(first.candidates().size(), second.candidates().size());
        for (int i = 0; i < first.candidates().size(); i++) {
            assertEquals(first.candidates().get(i).order(), second.candidates().get(i).order());
        }
    }

    private static RouteSnapshot snapshot(ParkGraph graph, List<RouteAttraction> attractions) {
        Map<String, RouteAttraction> byId = new LinkedHashMap<>();
        for (RouteAttraction attraction : attractions) {
            byId.put(attraction.id(), attraction);
        }
        return new RouteSnapshot("NORMAL", "MOCK", graph.version(), "2026-12-07 09:00:00",
                "R01", graph, byId, crowd(graph.areaNames().keySet()), List.of());
    }

    private static Map<String, BigDecimal> crowd(java.util.Set<String> areaCodes) {
        Map<String, BigDecimal> crowd = new LinkedHashMap<>();
        int index = 35;
        for (String areaCode : areaCodes) {
            crowd.put(areaCode, BigDecimal.valueOf(index));
            index += 10;
        }
        return crowd;
    }

    private static RouteAttraction attraction(String id, String areaCode, int waitMinutes) {
        return new RouteAttraction(id, "项目" + id, areaCode, waitMinutes);
    }

    private static ParkGraph demoGraph() {
        Map<String, String> names = new LinkedHashMap<>();
        names.put("R01", "园区入口区");
        names.put("R02", "冰雪娱乐区");
        names.put("R03", "滑雪体验区");
        names.put("R04", "冰雕观赏区");
        names.put("R05", "亲子互动区");
        names.put("R06", "休息服务区");
        List<AreaEdge> edges = new ArrayList<>();
        edges.add(edge("R01", "R04", 5));
        edges.add(edge("R01", "R02", 3));
        edges.add(edge("R04", "R05", 3));
        edges.add(edge("R02", "R05", 4));
        edges.add(edge("R05", "R03", 6));
        edges.add(edge("R02", "R03", 7));
        edges.add(edge("R01", "R06", 4));
        edges.add(edge("R05", "R06", 5));
        return new ParkGraph("park-graph-v1", names, edges);
    }

    private static AreaEdge edge(String from, String to, int minutes) {
        return new AreaEdge(from, to, minutes, true, false, null);
    }
}
