package com.snowvalley.algorithm.route;

import com.snowvalley.algorithm.cost.RawRouteCost;

import java.util.List;

/**
 * 搜索器输出。candidates 只包含已验证可达且满足 maxDuration 的完整路线。
 */
public record RouteSearchOutcome(List<CandidateRoute> candidates,
                                 int evaluatedOrders,
                                 int expandedNodes,
                                 boolean candidateLimitReached,
                                 boolean nodeLimitReached,
                                 boolean timeLimitReached,
                                 boolean heuristicSeedEvaluated,
                                 boolean fallbackUsed,
                                 int searchMillis,
                                 Integer minimumTotalMinutes) {

    public RouteSearchOutcome {
        candidates = List.copyOf(candidates);
    }

    public record CandidateRoute(List<String> order, RawRouteCost raw) {
        public CandidateRoute {
            order = List.copyOf(order);
        }
    }
}
