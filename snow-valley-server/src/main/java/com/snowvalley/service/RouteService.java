package com.snowvalley.service;

import com.snowvalley.algorithm.cost.CostBreakdown;
import com.snowvalley.algorithm.cost.RawRouteCost;
import com.snowvalley.algorithm.cost.RouteAttraction;
import com.snowvalley.algorithm.cost.RouteCostCalculator;
import com.snowvalley.algorithm.cost.RoutePreference;
import com.snowvalley.algorithm.cost.RouteSnapshot;
import com.snowvalley.algorithm.graph.ParkGraph;
import com.snowvalley.algorithm.graph.ParkGraphLoader;
import com.snowvalley.algorithm.graph.ShortestPathResult;
import com.snowvalley.algorithm.route.RouteSearchOutcome;
import com.snowvalley.algorithm.route.RouteSearcher;
import com.snowvalley.common.BusinessException;
import com.snowvalley.common.ResultCode;
import com.snowvalley.common.TimeFormats;
import com.snowvalley.dto.RouteRecommendRequest;
import com.snowvalley.entity.CrowdData;
import com.snowvalley.entity.ParkArea;
import com.snowvalley.entity.ParkAttraction;
import com.snowvalley.entity.ParkInfo;
import com.snowvalley.entity.QueueRecord;
import com.snowvalley.mapper.ParkAreaMapper;
import com.snowvalley.mapper.ParkAttractionMapper;
import com.snowvalley.security.RouteCredentialService;
import com.snowvalley.vo.RouteRecommendResultVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 路线推荐服务。只读：不写入 route_record 或历史表；保存由独立接口负责。
 *
 * <p>校验顺序：项目 ID 先去重，再检查去重后的数量不超过 8，然后校验空项目、无效 ID、
 * 关闭项目、无效起点与路网可达性。所有候选都在同一份 {@link RouteSnapshot} 上计算。</p>
 */
@Service
public class RouteService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final String ALGORITHM_VERSION = "route-v1";
    private static final int MAX_ATTRACTIONS = 8;
    private static final int MAX_ROUTES = 3;

    private final CurrentDataService currentDataService;
    private final ParkAreaMapper parkAreaMapper;
    private final ParkAttractionMapper parkAttractionMapper;
    private final ParkGraphLoader parkGraphLoader;
    private final RouteSearcher routeSearcher;
    private final RouteCostCalculator routeCostCalculator;
    private final RouteCredentialService routeCredentialService;

    public RouteService(CurrentDataService currentDataService,
                        ParkAreaMapper parkAreaMapper,
                        ParkAttractionMapper parkAttractionMapper,
                        ParkGraphLoader parkGraphLoader,
                        RouteSearcher routeSearcher,
                        RouteCostCalculator routeCostCalculator,
                        RouteCredentialService routeCredentialService) {
        this.currentDataService = currentDataService;
        this.parkAreaMapper = parkAreaMapper;
        this.parkAttractionMapper = parkAttractionMapper;
        this.parkGraphLoader = parkGraphLoader;
        this.routeSearcher = routeSearcher;
        this.routeCostCalculator = routeCostCalculator;
        this.routeCredentialService = routeCredentialService;
    }

    public RouteRecommendResultVO recommend(RouteRecommendRequest request) {
        long methodStart = System.nanoTime();

        List<Map<String, Object>> invalidItems = new ArrayList<>();
        LinkedHashMap<Long, String> unique = new LinkedHashMap<>();
        List<String> dropped = new ArrayList<>();
        for (String rawId : request.getAttractionIds()) {
            long id;
            try {
                id = Long.parseLong(rawId);
            } catch (NumberFormatException e) {
                invalidItems.add(invalidItem(rawId, "NOT_FOUND", "项目 ID 格式无效"));
                continue;
            }
            if (unique.putIfAbsent(id, rawId) != null) {
                dropped.add(rawId);
            }
        }
        if (unique.isEmpty()) {
            if (!invalidItems.isEmpty()) {
                throw new BusinessException(ResultCode.BAD_REQUEST,
                        "存在不可参与推荐的项目：" + invalidIds(invalidItems),
                        Map.of("invalidItems", invalidItems));
            }
            throw new BusinessException(ResultCode.BAD_REQUEST, "attractionIds 不能为空");
        }
        if (unique.size() > MAX_ATTRACTIONS) {
            throw new BusinessException(ResultCode.TOO_MANY_ATTRACTIONS,
                    "项目数量超过上限 8 个（去重后 " + unique.size() + " 个）");
        }

        RoutePreference preference;
        try {
            preference = RoutePreference.fromCode(request.getPreference());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ResultCode.BAD_REQUEST, e.getMessage());
        }

        ParkInfo park = currentDataService.requirePark();
        String scenario = park.getCurrentScenarioId();
        String source = park.getCurrentDataSource();
        LocalDateTime asOf = LocalDateTime.now(BUSINESS_ZONE);
        ParkGraph graph = parkGraphLoader.getGraph();

        List<ParkArea> areas = parkAreaMapper.selectAllActive();
        Map<Long, ParkArea> areaById = new LinkedHashMap<>();
        for (ParkArea area : areas) {
            areaById.put(area.getId(), area);
        }

        ParkArea startArea = resolveStartArea(request.getStartAreaId(), areaById, graph);
        String startAreaCode = startArea.getAreaCode();

        Map<Long, QueueRecord> queueByAttraction = currentDataService.latestQueueByAttraction(
                park, scenario, asOf);
        Map<Long, CrowdData> crowdByArea = currentDataService.latestCrowdByArea(park, scenario, asOf);

        List<ParkAttraction> attractionEntities = parkAttractionMapper.selectByIds(
                new ArrayList<>(unique.keySet()));
        Map<Long, ParkAttraction> attractionById = new LinkedHashMap<>();
        for (ParkAttraction attraction : attractionEntities) {
            attractionById.put(attraction.getId(), attraction);
        }

        List<RouteAttraction> selected = new ArrayList<>();
        for (Map.Entry<Long, String> entry : unique.entrySet()) {
            long id = entry.getKey();
            String rawId = entry.getValue();
            ParkAttraction attraction = attractionById.get(id);
            if (attraction == null) {
                invalidItems.add(invalidItem(rawId, "NOT_FOUND", "项目不存在"));
                continue;
            }
            if (!Integer.valueOf(1).equals(attraction.getStatus())) {
                invalidItems.add(invalidItem(rawId, "CLOSED", "项目已关闭"));
                continue;
            }
            ParkArea area = areaById.get(attraction.getAreaId());
            if (area == null || !Integer.valueOf(1).equals(area.getIsOpen())) {
                invalidItems.add(invalidItem(rawId, "CLOSED", "项目所在区域已关闭"));
                continue;
            }
            if (!graph.hasArea(area.getAreaCode())
                    || !graph.shortestPath(startAreaCode, area.getAreaCode()).reachable()) {
                invalidItems.add(invalidItem(rawId, "UNREACHABLE",
                        "路网配置 " + graph.version() + " 中无可用路径"));
                continue;
            }
            QueueRecord queue = queueByAttraction.get(id);
            selected.add(new RouteAttraction(Long.toString(id), attraction.getName(),
                    area.getAreaCode(), queue == null ? null : queue.getWaitingMinutes()));
        }
        if (!invalidItems.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "存在不可参与推荐的项目：" + invalidIds(invalidItems),
                    Map.of("invalidItems", invalidItems));
        }

        List<String> dataNotes = dataNotes(selected, areaById, attractionById,
                queueByAttraction, crowdByArea);

        Map<String, RouteAttraction> attractionsById = new LinkedHashMap<>();
        for (RouteAttraction attraction : selected) {
            attractionsById.put(attraction.id(), attraction);
        }
        // 路线契约规定缺失客流按 0 参与计算，但停留点仍标记 UNKNOWN 并写入 degradationNotes。
        Map<String, BigDecimal> crowdIndexByArea = new LinkedHashMap<>();
        for (ParkArea area : areas) {
            CrowdData crowd = crowdByArea.get(area.getId());
            crowdIndexByArea.put(area.getAreaCode(),
                    crowd == null ? BigDecimal.ZERO : crowd.getCrowdIndex());
        }

        RouteSnapshot snapshot = new RouteSnapshot(scenario, source, graph.version(),
                asOf.format(TimeFormats.DATE_TIME), startAreaCode, graph,
                attractionsById, crowdIndexByArea, dataNotes);
        long queryMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - methodStart);

        RouteSearchOutcome outcome = routeSearcher.search(snapshot, selected, request.getMaxDuration());
        long searchMillis = outcome.searchMillis();

        long scoreStart = System.nanoTime();
        RouteRecommendResultVO result = new RouteRecommendResultVO();
        result.setDataSource(source);
        result.setScenarioId(scenario);
        result.setComputedAt(snapshot.computedAt());
        result.setAlgorithmVersion(ALGORITHM_VERSION);
        result.setGraphVersion(graph.version());
        result.setCandidateCount(outcome.candidates().size());
        result.setSearchLimitReached(outcome.candidateLimitReached() || outcome.nodeLimitReached());
        result.setDroppedDuplicateIds(dropped);

        List<String> notes = new ArrayList<>(dataNotes);
        notes.addAll(searchNotes(outcome));
        result.setDegradationNotes(notes);
        result.setDegraded(outcome.candidateLimitReached() || outcome.nodeLimitReached()
                || outcome.timeLimitReached() || outcome.fallbackUsed() || !dataNotes.isEmpty());

        if (outcome.candidates().isEmpty()) {
            result.setRoutes(List.of());
            result.setDeduplicated(false);
            result.setCandidateCount(0);
            if (outcome.minimumTotalMinutes() != null) {
                notes.add("在已验证的完整路线中，最短等待+步行耗时 "
                        + outcome.minimumTotalMinutes() + " 分钟，超过预算 "
                        + request.getMaxDuration() + " 分钟");
            } else {
                notes.add("当前起点与所选项目之间没有可达的完整路线");
            }
            result.setDegradationNotes(notes);
            long scoreMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - scoreStart);
            result.setAlgorithmDebug(debug(outcome, queryMillis, searchMillis, scoreMillis,
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - methodStart)));
            throw new BusinessException(ResultCode.NO_FEASIBLE_ROUTE,
                    "当前时长内无法完成所选项目，请调整时长或减少项目", result);
        }

        int waitReference = 0;
        int walkReference = 0;
        for (RouteSearchOutcome.CandidateRoute candidate : outcome.candidates()) {
            waitReference = Math.max(waitReference, candidate.raw().totalWaitMinutes());
            walkReference = Math.max(walkReference, candidate.raw().totalWalkMinutes());
        }
        List<RouteRecommendResultVO.RoutePlanVO> plans = buildPlans(
                outcome.candidates(), preference, waitReference, walkReference,
                startAreaCode, request.getMaxDuration(), areaById, attractionById,
                crowdByArea, queueByAttraction, graph, outcome, dataNotes);
        attachSaveTokens(plans, request, unique, park, scenario, source, snapshot);
        result.setRoutes(plans);
        result.setDeduplicated(result.getRoutes().size() < MAX_ROUTES);
        long scoreMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - scoreStart);
        result.setAlgorithmDebug(debug(outcome, queryMillis, searchMillis, scoreMillis,
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - methodStart)));
        return result;
    }

    private void attachSaveTokens(List<RouteRecommendResultVO.RoutePlanVO> plans,
                                  RouteRecommendRequest request,
                                  Map<Long, String> unique,
                                  ParkInfo park,
                                  String scenario,
                                  String source,
                                  RouteSnapshot snapshot) {
        List<String> inputIds = new ArrayList<>();
        for (Long id : unique.keySet()) {
            inputIds.add(Long.toString(id));
        }
        RouteCredentialService.Input input = new RouteCredentialService.Input(
                request.getStartAreaId(), request.getPreference(), request.getMaxDuration(), inputIds);
        RouteCredentialService.Snapshot credentialSnapshot = new RouteCredentialService.Snapshot(
                scenario, source, park.getScenarioRevision(), ALGORITHM_VERSION,
                snapshot.graphVersion(), snapshot.computedAt());
        for (RouteRecommendResultVO.RoutePlanVO plan : plans) {
            plan.setSaveToken(routeCredentialService.issue(
                    input, credentialSnapshot, toCredentialPlan(plan)));
        }
    }

    private RouteCredentialService.Plan toCredentialPlan(
            RouteRecommendResultVO.RoutePlanVO plan) {
        List<RouteCredentialService.Stop> stops = new ArrayList<>();
        for (RouteRecommendResultVO.RouteStopVO stop : plan.getAttractions()) {
            stops.add(new RouteCredentialService.Stop(
                    stop.getId(),
                    stop.getSequence(),
                    stop.getWaitMinutes(),
                    stop.getCrowdLevel(),
                    stop.getWalkMinutesFromPrevious() == null ? 0 : stop.getWalkMinutesFromPrevious(),
                    stop.getDataQuality() == null ? "UNKNOWN" : stop.getDataQuality(),
                    stop.getName(),
                    stop.getAreaId(),
                    stop.getAreaCode(),
                    stop.getAreaName()
            ));
        }
        return new RouteCredentialService.Plan(plan.getRouteName(), plan.getAppliedPreference(),
                plan.getTotalWaitMinutes(), plan.getTotalWalkMinutes(),
                plan.getCrowdCost(), plan.getTotalCost(), stops);
    }

    private List<RouteRecommendResultVO.RoutePlanVO> buildPlans(
            List<RouteSearchOutcome.CandidateRoute> candidates,
            RoutePreference primaryPreference,
            int waitReference,
            int walkReference,
            String startAreaCode,
            int maxDuration,
            Map<Long, ParkArea> areaById,
            Map<Long, ParkAttraction> attractionById,
            Map<Long, CrowdData> crowdByArea,
            Map<Long, QueueRecord> queueByAttraction,
            ParkGraph graph,
            RouteSearchOutcome outcome,
            List<String> dataNotes) {

        List<RoutePreference> slots = List.of(
                primaryPreference, RoutePreference.LESS_QUEUE, RoutePreference.LESS_WALK);
        LinkedHashMap<String, RouteRecommendResultVO.RoutePlanVO> plans = new LinkedHashMap<>();
        for (RoutePreference preference : slots) {
            ScoredCandidate best = pickBest(candidates, preference, waitReference, walkReference);
            String key = orderKey(best.candidate.order());
            if (plans.containsKey(key)) {
                continue;
            }
            plans.put(key, toPlan(preference, primaryPreference, best, waitReference, walkReference,
                    startAreaCode, maxDuration, areaById, attractionById, crowdByArea,
                    queueByAttraction, graph, outcome, dataNotes));
        }

        if (plans.size() == 1) {
            RouteRecommendResultVO.RoutePlanVO only = plans.values().iterator().next();
            only.setReason("当前数据下主偏好、少排队、少走路得到相同项目顺序，仅展示一条；"
                    + "等待 " + only.getTotalWaitMinutes() + " 分钟、步行 "
                    + only.getTotalWalkMinutes() + " 分钟、拥挤评分 " + only.getWNorm() + "。"
                    + searchSuffix(outcome, dataNotes)
                    + requiredCrowdedNote(
                    only.getAttractions().stream()
                            .map(RouteRecommendResultVO.RouteStopVO::getId).toList(),
                    areaById, attractionById, crowdByArea));
        }
        return new ArrayList<>(plans.values());
    }

    /**
     * 必选项目落在高拥挤区域时明确提示“保留到访”，不通过删除必选项目规避拥挤。
     * 仅影响说明文案，不改变候选顺序或成本计算。
     */
    private String requiredCrowdedNote(List<String> order,
                                       Map<Long, ParkArea> areaById,
                                       Map<Long, ParkAttraction> attractionById,
                                       Map<Long, CrowdData> crowdByArea) {
        LinkedHashSet<String> notes = new LinkedHashSet<>();
        for (String attractionId : order) {
            ParkAttraction attraction = attractionById.get(Long.parseLong(attractionId));
            if (attraction == null) {
                continue;
            }
            CrowdData crowd = crowdByArea.get(attraction.getAreaId());
            if (crowd == null || crowd.getCrowdIndex() == null
                    || CrowdIndexCalculator.levelIndex(crowd.getCrowdIndex()) < 81) {
                continue;
            }
            ParkArea area = areaById.get(attraction.getAreaId());
            notes.add("必经项目「" + attraction.getName() + "」位于高拥挤区域"
                    + (area == null ? "" : area.getAreaCode())
                    + "（指数 " + crowd.getCrowdIndex().toPlainString() + "），已保留到访");
        }
        return notes.isEmpty() ? "" : "提示：" + String.join("；", notes) + "，请预留排队时间。";
    }

    private RouteRecommendResultVO.RoutePlanVO toPlan(
            RoutePreference preference,
            RoutePreference primaryPreference,
            ScoredCandidate best,
            int waitReference,
            int walkReference,
            String startAreaCode,
            int maxDuration,
            Map<Long, ParkArea> areaById,
            Map<Long, ParkAttraction> attractionById,
            Map<Long, CrowdData> crowdByArea,
            Map<Long, QueueRecord> queueByAttraction,
            ParkGraph graph,
            RouteSearchOutcome outcome,
            List<String> dataNotes) {

        RouteSearchOutcome.CandidateRoute candidate = best.candidate();
        CostBreakdown breakdown = best.breakdown();
        RouteRecommendResultVO.RoutePlanVO plan = new RouteRecommendResultVO.RoutePlanVO();
        plan.setRouteName(routeName(preference));
        plan.setAppliedPreference(preference.code());
        plan.setTotalWaitMinutes(candidate.raw().totalWaitMinutes());
        plan.setTotalWalkMinutes(candidate.raw().totalWalkMinutes());
        plan.setCrowdCost(breakdown.wNorm());
        plan.setTotalCost(breakdown.totalCost());
        plan.setBudgetNote("预算仅含等待与步行，不含体验时长和返程；本次上限 "
                + maxDuration + " 分钟");
        plan.setAttractions(toStops(candidate.order(), startAreaCode, areaById, attractionById,
                crowdByArea, queueByAttraction, graph));
        plan.setCrowdExposureIndex(candidate.raw().crowdExposureIndex());
        plan.setAlpha(breakdown.alpha());
        plan.setBeta(breakdown.beta());
        plan.setGamma(breakdown.gamma());
        plan.setTNorm(breakdown.tNorm());
        plan.setDNorm(breakdown.dNorm());
        plan.setWNorm(breakdown.wNorm());
        plan.setWaitReferenceMinutes(waitReference);
        plan.setWalkReferenceMinutes(walkReference);
        plan.setAreaSequence(candidate.raw().areaSequence());

        String prefix = preference == primaryPreference
                ? "在同一候选集上按" + label(preference) + "权重计算，综合评分最低；"
                : "在同一候选集上按" + label(preference) + "权重重排，综合评分最低；";
        plan.setReason(prefix + "等待 " + candidate.raw().totalWaitMinutes() + " 分钟、步行 "
                + candidate.raw().totalWalkMinutes() + " 分钟、拥挤评分 "
                + breakdown.wNorm() + "。" + searchSuffix(outcome, dataNotes)
                + requiredCrowdedNote(candidate.order(), areaById, attractionById, crowdByArea));
        return plan;
    }

    private List<RouteRecommendResultVO.RouteStopVO> toStops(
            List<String> order,
            String startAreaCode,
            Map<Long, ParkArea> areaById,
            Map<Long, ParkAttraction> attractionById,
            Map<Long, CrowdData> crowdByArea,
            Map<Long, QueueRecord> queueByAttraction,
            ParkGraph graph) {

        List<RouteRecommendResultVO.RouteStopVO> stops = new ArrayList<>();
        String previousArea = startAreaCode;
        Map<String, ShortestPathResult> legCache = new HashMap<>();
        int sequence = 1;
        for (String attractionId : order) {
            long id = Long.parseLong(attractionId);
            ParkAttraction attraction = attractionById.get(id);
            ParkArea area = areaById.get(attraction.getAreaId());
            final String legFrom = previousArea;
            ShortestPathResult leg = legCache.computeIfAbsent(
                    legFrom + "->" + area.getAreaCode(),
                    key -> graph.shortestPath(legFrom, area.getAreaCode()));
            QueueRecord queue = queueByAttraction.get(id);
            CrowdData crowd = crowdByArea.get(area.getId());

            RouteRecommendResultVO.RouteStopVO stop = new RouteRecommendResultVO.RouteStopVO();
            stop.setId(attractionId);
            stop.setName(attraction.getName());
            stop.setAreaId(Long.toString(area.getId()));
            stop.setAreaCode(area.getAreaCode());
            stop.setAreaName(area.getAreaName());
            stop.setSequence(sequence++);
            stop.setWaitMinutes(queue == null ? null : queue.getWaitingMinutes());
            stop.setWalkMinutesFromPrevious(leg.reachable() ? leg.minutes() : null);
            if (crowd != null) {
                stop.setCrowdIndex(crowd.getCrowdIndex().doubleValue());
                stop.setCrowdLevelIndex(CrowdIndexCalculator.levelIndex(crowd.getCrowdIndex()));
                stop.setCrowdLevel(CrowdIndexCalculator.level(
                        CrowdIndexCalculator.levelIndex(crowd.getCrowdIndex())));
            }
            stop.setDataQuality(queue != null && crowd != null ? "KNOWN" : "UNKNOWN");
            stops.add(stop);
            previousArea = area.getAreaCode();
        }
        return stops;
    }

    private ScoredCandidate pickBest(List<RouteSearchOutcome.CandidateRoute> candidates,
                                     RoutePreference preference,
                                     int waitReference,
                                     int walkReference) {
        ScoredCandidate best = null;
        for (RouteSearchOutcome.CandidateRoute candidate : candidates) {
            CostBreakdown breakdown = routeCostCalculator.normalize(
                    preference, candidate.raw(), waitReference, walkReference);
            ScoredCandidate scored = new ScoredCandidate(candidate, breakdown);
            if (best == null || compare(scored, best) < 0) {
                best = scored;
            }
        }
        return best;
    }

    private int compare(ScoredCandidate left, ScoredCandidate right) {
        int compared = compareNullable(left.breakdown().totalCost(), right.breakdown().totalCost());
        if (compared != 0) {
            return compared;
        }
        compared = Integer.compare(left.candidate().raw().totalWaitMinutes(),
                right.candidate().raw().totalWaitMinutes());
        if (compared != 0) {
            return compared;
        }
        compared = Integer.compare(left.candidate().raw().totalWalkMinutes(),
                right.candidate().raw().totalWalkMinutes());
        if (compared != 0) {
            return compared;
        }
        compared = compareNullable(left.breakdown().wNorm(), right.breakdown().wNorm());
        if (compared != 0) {
            return compared;
        }
        return orderKey(left.candidate().order()).compareTo(orderKey(right.candidate().order()));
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

    private ParkArea resolveStartArea(String startAreaId, Map<Long, ParkArea> areaById,
                                      ParkGraph graph) {
        long id;
        try {
            id = Long.parseLong(startAreaId);
        } catch (NumberFormatException e) {
            throw invalidStart(startAreaId, "起点区域 ID 格式无效");
        }
        ParkArea area = areaById.get(id);
        if (area == null || !Integer.valueOf(1).equals(area.getIsOpen())
                || !graph.hasArea(area.getAreaCode())) {
            throw invalidStart(startAreaId, "起点区域不存在、已关闭或不在路网中");
        }
        return area;
    }

    private BusinessException invalidStart(String areaId, String message) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("areaId", areaId);
        item.put("reason", "INVALID_START_AREA");
        item.put("message", message);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("invalidItems", List.of(item));
        return new BusinessException(ResultCode.BAD_REQUEST, "起点区域无效", data);
    }

    private Map<String, Object> invalidItem(String attractionId, String reason, String message) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("attractionId", attractionId);
        item.put("reason", reason);
        item.put("message", message);
        return item;
    }

    private String invalidIds(List<Map<String, Object>> invalidItems) {
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        for (Map<String, Object> item : invalidItems) {
            ids.add(String.valueOf(item.get("attractionId")));
        }
        return String.join("、", ids);
    }

    private List<String> dataNotes(List<RouteAttraction> selected,
                                   Map<Long, ParkArea> areaById,
                                   Map<Long, ParkAttraction> attractionById,
                                   Map<Long, QueueRecord> queueByAttraction,
                                   Map<Long, CrowdData> crowdByArea) {
        List<String> notes = new ArrayList<>();
        LinkedHashSet<String> missingCrowdAreas = new LinkedHashSet<>();
        for (RouteAttraction attraction : selected) {
            if (attraction.waitMinutes() == null) {
                notes.add("项目 " + attraction.id() + "（" + attraction.name()
                        + "）缺少当前场景排队数据，等待时间按 0 分钟计并标记 UNKNOWN");
            }
            ParkAttraction entity = attractionById.get(Long.parseLong(attraction.id()));
            ParkArea area = entity == null ? null : areaById.get(entity.getAreaId());
            if (area != null && crowdByArea.get(area.getId()) == null) {
                missingCrowdAreas.add(area.getAreaCode());
            }
        }
        for (String areaCode : missingCrowdAreas) {
            notes.add("区域 " + areaCode + " 缺少当前场景客流数据，"
                    + "拥挤成本按 0 参与计算并标记 UNKNOWN");
        }
        return notes;
    }

    private List<String> searchNotes(RouteSearchOutcome outcome) {
        List<String> notes = new ArrayList<>();
        if (outcome.candidateLimitReached()) {
            notes.add("候选数量达到上限 " + RouteSearcher.DEFAULT_MAX_CANDIDATES
                    + "，搜索被截断，结果不代表全局最优");
        }
        if (outcome.nodeLimitReached()) {
            notes.add("搜索扩展节点达到上限 " + RouteSearcher.DEFAULT_MAX_EXPANDED_NODES
                    + "，结果不代表全局最优");
        }
        if (outcome.timeLimitReached()) {
            notes.add("搜索达到 " + RouteSearcher.DEFAULT_TIME_BUDGET_MILLIS
                    + " ms 时间安全阀，仅返回已验证的完整路线；时间受限时相同输入可能无法完全复现");
        }
        if (outcome.fallbackUsed()) {
            notes.add("未在搜索预算内找到可行候选，使用确定性最近邻兜底路线");
        }
        return notes;
    }

    private String searchSuffix(RouteSearchOutcome outcome, List<String> dataNotes) {
        StringBuilder suffix = new StringBuilder();
        if (outcome.candidateLimitReached() || outcome.nodeLimitReached()) {
            suffix.append(" 搜索达到候选/节点上限，结果不代表全局最优。");
        }
        if (outcome.timeLimitReached()) {
            suffix.append(" 搜索达到时间安全阀，仅返回已验证的完整路线。");
        }
        if (outcome.fallbackUsed()) {
            suffix.append(" 搜索受限，使用确定性最近邻兜底。");
        }
        if (!dataNotes.isEmpty()) {
            suffix.append(" 部分等待/客流数据缺失，已按 0 计入并标记 UNKNOWN。");
        }
        return suffix.toString();
    }

    private RouteRecommendResultVO.AlgorithmDebugVO debug(RouteSearchOutcome outcome,
                                                          long queryMillis,
                                                          long searchMillis,
                                                          long scoreMillis,
                                                          long totalMillis) {
        RouteRecommendResultVO.AlgorithmDebugVO debug = new RouteRecommendResultVO.AlgorithmDebugVO();
        debug.setCandidateLimit(RouteSearcher.DEFAULT_MAX_CANDIDATES);
        debug.setExpandedNodes(outcome.expandedNodes());
        debug.setEvaluatedOrders(outcome.evaluatedOrders());
        debug.setFeasibleCandidates(outcome.candidates().size());
        debug.setMinimumTotalMinutes(outcome.minimumTotalMinutes());
        debug.setCandidateLimitReached(outcome.candidateLimitReached());
        debug.setNodeLimitReached(outcome.nodeLimitReached());
        debug.setTimeLimitReached(outcome.timeLimitReached());
        debug.setHeuristicSeedEvaluated(outcome.heuristicSeedEvaluated());
        debug.setFallbackUsed(outcome.fallbackUsed());
        debug.setDeterministic(!outcome.timeLimitReached());
        debug.setQueryMillis(queryMillis);
        debug.setSearchMillis(searchMillis);
        debug.setScoreMillis(scoreMillis);
        debug.setTotalMillis(totalMillis);
        debug.setSerializationNote("序列化在服务返回后由框架完成，端到端耗时见访问日志");
        return debug;
    }

    private String routeName(RoutePreference preference) {
        return label(preference) + "推荐路线";
    }

    private String label(RoutePreference preference) {
        return switch (preference) {
            case BALANCED -> "综合体验";
            case LESS_QUEUE -> "少排队";
            case LESS_WALK -> "少走路";
            case AVOID_CROWD -> "避开拥挤";
        };
    }

    private String orderKey(List<String> order) {
        return String.join("-", order);
    }

    private record ScoredCandidate(RouteSearchOutcome.CandidateRoute candidate,
                                   CostBreakdown breakdown) {
    }
}
