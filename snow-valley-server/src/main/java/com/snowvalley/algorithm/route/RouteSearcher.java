package com.snowvalley.algorithm.route;

import com.snowvalley.algorithm.cost.RawRouteCost;
import com.snowvalley.algorithm.cost.RouteAttraction;
import com.snowvalley.algorithm.cost.RouteCostCalculator;
import com.snowvalley.algorithm.cost.RouteSnapshot;
import com.snowvalley.algorithm.graph.ShortestPathResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 有界 DFS 候选搜索器。
 *
 * <ul>
 *   <li>项目按数字 ID 升序展开，保证无时间降级时结果确定；</li>
 *   <li>当前累计时长（T + 已走路分钟）超过 maxDuration 时剪枝；</li>
 *   <li>候选上限 5000、扩展节点上限 60000、时间安全阀 500 ms；</li>
 *   <li>搜索受限且没有可行候选时，只尝试一次确定性最近邻兜底；兜底也不可达/超预算则不返回方案。</li>
 * </ul>
 */
@Component
public class RouteSearcher {

    public static final int DEFAULT_MAX_CANDIDATES = 5000;
    public static final int DEFAULT_MAX_EXPANDED_NODES = 60_000;
    public static final long DEFAULT_TIME_BUDGET_MILLIS = 500L;

    private final RouteCostCalculator calculator;
    private final int maxCandidates;
    private final int maxExpandedNodes;
    private final long timeBudgetMillis;

    @Autowired
    public RouteSearcher(RouteCostCalculator calculator) {
        this(calculator, DEFAULT_MAX_CANDIDATES, DEFAULT_MAX_EXPANDED_NODES, DEFAULT_TIME_BUDGET_MILLIS);
    }

    private RouteSearcher(RouteCostCalculator calculator, int maxCandidates,
                          int maxExpandedNodes, long timeBudgetMillis) {
        this.calculator = calculator;
        this.maxCandidates = maxCandidates;
        this.maxExpandedNodes = maxExpandedNodes;
        this.timeBudgetMillis = timeBudgetMillis;
    }

    static RouteSearcher forTest(RouteCostCalculator calculator, int maxCandidates,
                                 int maxExpandedNodes, long timeBudgetMillis) {
        return new RouteSearcher(calculator, maxCandidates, maxExpandedNodes, timeBudgetMillis);
    }

    public RouteSearchOutcome search(RouteSnapshot snapshot,
                                     List<RouteAttraction> selected,
                                     int maxDuration) {
        long startNanos = System.nanoTime();
        List<RouteAttraction> ordered = new ArrayList<>(selected);
        ordered.sort(Comparator.comparingLong(item -> numericId(item.id())));

        State state = new State(
                startNanos + TimeUnit.MILLISECONDS.toNanos(timeBudgetMillis),
                maxDuration,
                totalWaitMinutes(ordered));

        List<String> seedOrder = nearestNeighbour(snapshot, ordered);
        RawRouteCost seedRaw = null;
        if (seedOrder != null) {
            seedRaw = calculator.evaluateRaw(snapshot, seedOrder);
            state.heuristicSeedEvaluated = true;
            state.evaluatedOrders++;
            recordMinimum(state, seedRaw);
        }

        if (!ordered.isEmpty() && state.totalWait <= maxDuration) {
            boolean[] used = new boolean[ordered.size()];
            dfs(snapshot, ordered, used, new ArrayList<>(), snapshot.startAreaCode(), 0, state);
        }

        if (state.candidates.isEmpty() && seedRaw != null
                && isFeasible(state.totalWait, seedRaw, maxDuration)) {
            state.candidates.add(new RouteSearchOutcome.CandidateRoute(seedOrder, seedRaw));
            state.fallbackUsed = true;
        }

        int searchMillis = (int) TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
        return new RouteSearchOutcome(state.candidates, state.evaluatedOrders, state.expandedNodes,
                state.candidateLimitReached, state.nodeLimitReached, state.timeLimitReached,
                state.heuristicSeedEvaluated, state.fallbackUsed, searchMillis,
                state.minimumTotalMinutes);
    }

    private void dfs(RouteSnapshot snapshot,
                     List<RouteAttraction> ordered,
                     boolean[] used,
                     List<RouteAttraction> path,
                     String currentArea,
                     int currentWalk,
                     State state) {
        if (state.stopped) {
            return;
        }
        state.expandedNodes++;
        if (state.expandedNodes > maxExpandedNodes) {
            state.nodeLimitReached = true;
            state.stopped = true;
            return;
        }
        if (System.nanoTime() > state.deadlineNanos) {
            state.timeLimitReached = true;
            state.stopped = true;
            return;
        }

        if (path.size() == ordered.size()) {
            if (state.candidates.size() >= maxCandidates) {
                state.candidateLimitReached = true;
                state.stopped = true;
                return;
            }
            List<String> order = new ArrayList<>(path.size());
            for (RouteAttraction attraction : path) {
                order.add(attraction.id());
            }
            RawRouteCost raw = calculator.evaluateRaw(snapshot, order);
            state.evaluatedOrders++;
            if (raw.reachable() && raw.totalWalkMinutes() != null) {
                state.candidates.add(new RouteSearchOutcome.CandidateRoute(order, raw));
                recordMinimum(state, raw);
            }
            return;
        }

        for (int i = 0; i < ordered.size(); i++) {
            if (state.stopped) {
                return;
            }
            if (used[i]) {
                continue;
            }
            if (System.nanoTime() > state.deadlineNanos) {
                state.timeLimitReached = true;
                state.stopped = true;
                return;
            }
            RouteAttraction next = ordered.get(i);
            ShortestPathResult leg = state.pathCache.computeIfAbsent(
                    currentArea + "->" + next.areaCode(),
                    key -> snapshot.graph().shortestPath(currentArea, next.areaCode()));
            if (!leg.reachable()) {
                continue;
            }
            int nextWalk = currentWalk + leg.minutes();
            if (state.totalWait + nextWalk > state.maxDuration) {
                continue;
            }
            used[i] = true;
            path.add(next);
            dfs(snapshot, ordered, used, path, next.areaCode(), nextWalk, state);
            path.remove(path.size() - 1);
            used[i] = false;
        }
    }

    private List<String> nearestNeighbour(RouteSnapshot snapshot, List<RouteAttraction> ordered) {
        List<RouteAttraction> remaining = new ArrayList<>(ordered);
        List<String> order = new ArrayList<>();
        String currentArea = snapshot.startAreaCode();
        while (!remaining.isEmpty()) {
            RouteAttraction best = null;
            int bestMinutes = Integer.MAX_VALUE;
            long bestId = Long.MAX_VALUE;
            for (RouteAttraction candidate : remaining) {
                ShortestPathResult path = snapshot.graph().shortestPath(
                        currentArea, candidate.areaCode());
                if (!path.reachable()) {
                    continue;
                }
                long candidateId = numericId(candidate.id());
                if (path.minutes() < bestMinutes
                        || (path.minutes() == bestMinutes && candidateId < bestId)) {
                    best = candidate;
                    bestMinutes = path.minutes();
                    bestId = candidateId;
                }
            }
            if (best == null) {
                return null;
            }
            order.add(best.id());
            remaining.remove(best);
            currentArea = best.areaCode();
        }
        return order;
    }

    private static boolean isFeasible(int totalWait, RawRouteCost raw, int maxDuration) {
        return raw != null && raw.reachable() && raw.totalWalkMinutes() != null
                && totalWait + raw.totalWalkMinutes() <= maxDuration;
    }

    private static void recordMinimum(State state, RawRouteCost raw) {
        if (raw == null || !raw.reachable() || raw.totalWalkMinutes() == null) {
            return;
        }
        int total = state.totalWait + raw.totalWalkMinutes();
        if (state.minimumTotalMinutes == null || total < state.minimumTotalMinutes) {
            state.minimumTotalMinutes = total;
        }
    }

    private static int totalWaitMinutes(List<RouteAttraction> attractions) {
        int total = 0;
        for (RouteAttraction attraction : attractions) {
            if (attraction.waitMinutes() != null) {
                total += attraction.waitMinutes();
            }
        }
        return total;
    }

    private static long numericId(String id) {
        try {
            return Long.parseLong(id);
        } catch (NumberFormatException e) {
            return Long.MAX_VALUE;
        }
    }

    private static final class State {
        private final long deadlineNanos;
        private final int maxDuration;
        private final int totalWait;
        private final List<RouteSearchOutcome.CandidateRoute> candidates = new ArrayList<>();
        private final Map<String, ShortestPathResult> pathCache = new HashMap<>();
        private int evaluatedOrders;
        private int expandedNodes;
        private Integer minimumTotalMinutes;
        private boolean candidateLimitReached;
        private boolean nodeLimitReached;
        private boolean timeLimitReached;
        private boolean heuristicSeedEvaluated;
        private boolean fallbackUsed;
        private boolean stopped;

        private State(long deadlineNanos, int maxDuration, int totalWait) {
            this.deadlineNanos = deadlineNanos;
            this.maxDuration = maxDuration;
            this.totalWait = totalWait;
        }
    }
}
