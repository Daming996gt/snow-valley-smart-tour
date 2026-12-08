package com.snowvalley.algorithm.graph;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * 带版本的示意园区带权图。节点为区域编码，边权为步行分钟。
 * 仅实现确定性 Dijkstra；不把像素坐标换算为米，也不从示意图推断单双向。
 */
public final class ParkGraph {

    private final String version;
    private final Map<String, String> areaNames;
    private final List<AreaEdge> edges;
    private final Map<String, List<AreaEdge>> adjacency;

    public ParkGraph(String version, Map<String, String> areaNames, List<AreaEdge> edges) {
        if (version == null || version.isBlank()) {
            throw new IllegalArgumentException("路网版本不能为空");
        }
        if (areaNames == null || areaNames.isEmpty()) {
            throw new IllegalArgumentException("路网节点不能为空");
        }
        this.version = version;
        this.areaNames = Collections.unmodifiableMap(new LinkedHashMap<>(areaNames));
        this.edges = List.copyOf(edges);

        Map<String, List<AreaEdge>> graph = new HashMap<>();
        for (String areaCode : this.areaNames.keySet()) {
            graph.put(areaCode, new ArrayList<>());
        }
        Set<String> directedPairs = new HashSet<>();
        for (AreaEdge edge : this.edges) {
            if (!this.areaNames.containsKey(edge.from()) || !this.areaNames.containsKey(edge.to())) {
                throw new IllegalArgumentException("边引用了未定义区域: " + edge.from() + " -> " + edge.to());
            }
            addDirected(graph, directedPairs, edge);
            if (edge.bidirectional()) {
                addDirected(graph, directedPairs, edge.reversed());
            }
        }
        for (List<AreaEdge> list : graph.values()) {
            list.sort(Comparator.comparing(AreaEdge::to));
        }
        this.adjacency = Collections.unmodifiableMap(graph);
    }

    private static void addDirected(Map<String, List<AreaEdge>> graph, Set<String> directedPairs,
                                    AreaEdge edge) {
        String key = edge.from() + "->" + edge.to();
        if (!directedPairs.add(key)) {
            throw new IllegalArgumentException("存在重复的有向边: " + key);
        }
        graph.get(edge.from()).add(edge);
    }

    public String version() {
        return version;
    }

    public Map<String, String> areaNames() {
        return areaNames;
    }

    public List<AreaEdge> edges() {
        return edges;
    }

    public int directedEdgeCount() {
        int count = 0;
        for (List<AreaEdge> list : adjacency.values()) {
            count += list.size();
        }
        return count;
    }

    public boolean hasArea(String areaCode) {
        return areaNames.containsKey(areaCode);
    }

    /**
     * 最短路径。同区返回 0 分钟与单节点序列；不可达返回 reachable=false、minutes=-1。
     * 同距时按区域编码稳定选择，保证同一配置下结果可复现。
     */
    public ShortestPathResult shortestPath(String from, String to) {
        if (!areaNames.containsKey(from)) {
            throw new IllegalArgumentException("未知起点区域: " + from);
        }
        if (!areaNames.containsKey(to)) {
            throw new IllegalArgumentException("未知终点区域: " + to);
        }
        if (from.equals(to)) {
            return ShortestPathResult.sameArea(from);
        }

        Map<String, Integer> distance = new HashMap<>();
        Map<String, String> previous = new HashMap<>();
        Map<String, Integer> previousMinutes = new HashMap<>();
        PriorityQueue<QueueEntry> queue = new PriorityQueue<>(
                Comparator.comparingInt(QueueEntry::distance).thenComparing(QueueEntry::areaCode));

        distance.put(from, 0);
        queue.add(new QueueEntry(from, 0));
        while (!queue.isEmpty()) {
            QueueEntry current = queue.poll();
            if (current.distance() != distance.get(current.areaCode())) {
                continue;
            }
            if (current.areaCode().equals(to)) {
                break;
            }
            for (AreaEdge edge : adjacency.get(current.areaCode())) {
                int nextDistance = current.distance() + edge.minutes();
                Integer known = distance.get(edge.to());
                if (known == null || nextDistance < known) {
                    distance.put(edge.to(), nextDistance);
                    previous.put(edge.to(), current.areaCode());
                    previousMinutes.put(edge.to(), edge.minutes());
                    queue.add(new QueueEntry(edge.to(), nextDistance));
                }
            }
        }

        if (!distance.containsKey(to)) {
            return ShortestPathResult.unreachable();
        }

        LinkedList<String> sequence = new LinkedList<>();
        LinkedList<Integer> edgeMinutes = new LinkedList<>();
        String cursor = to;
        while (true) {
            sequence.addFirst(cursor);
            if (cursor.equals(from)) {
                break;
            }
            Integer minutes = previousMinutes.get(cursor);
            String parent = previous.get(cursor);
            if (minutes == null || parent == null) {
                return ShortestPathResult.unreachable();
            }
            edgeMinutes.addFirst(minutes);
            cursor = parent;
        }
        return new ShortestPathResult(true, distance.get(to), sequence, edgeMinutes);
    }

    private record QueueEntry(String areaCode, int distance) {
    }
}
