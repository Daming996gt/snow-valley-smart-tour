package com.snowvalley.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.snowvalley.common.BusinessException;
import com.snowvalley.common.PageResult;
import com.snowvalley.common.ResultCode;
import com.snowvalley.common.TimeFormats;
import com.snowvalley.common.TimeParams;
import com.snowvalley.dto.RouteHistoryQuery;
import com.snowvalley.dto.RouteSaveRequest;
import com.snowvalley.entity.RouteItem;
import com.snowvalley.entity.RouteRecord;
import com.snowvalley.mapper.RouteItemMapper;
import com.snowvalley.mapper.RouteRecordMapper;
import com.snowvalley.security.RouteCredentialService;
import com.snowvalley.vo.RouteHistoryItemVO;
import com.snowvalley.vo.RouteSaveResultVO;
import com.snowvalley.vo.SavedRouteDetailVO;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 路线保存、历史与详情。保存前用后端签名凭据重新校验完整快照及来源，
 * 事务内写入 route_record 与 route_item；相同用户与凭据重复保存返回同一记录。
 */
@Service
public class RouteHistoryService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final Set<String> SORT_COLUMNS = Set.of("computed_at", "id");

    private final RouteCredentialService routeCredentialService;
    private final RouteRecordMapper routeRecordMapper;
    private final RouteItemMapper routeItemMapper;

    public RouteHistoryService(RouteCredentialService routeCredentialService,
                               RouteRecordMapper routeRecordMapper,
                               RouteItemMapper routeItemMapper) {
        this.routeCredentialService = routeCredentialService;
        this.routeRecordMapper = routeRecordMapper;
        this.routeItemMapper = routeItemMapper;
    }

    @Transactional
    public RouteSaveResultVO save(RouteSaveRequest request, long userId) {
        RouteCredentialService.Credential credential =
                routeCredentialService.verify(request.getSaveToken());
        verifyRequestMatchesCredential(request, credential);

        String tokenHash = routeCredentialService.tokenHash(request.getSaveToken());
        RouteRecord existing = routeRecordMapper.findByUserAndTokenHash(userId, tokenHash);
        if (existing != null) {
            return toSaveResult(existing, true);
        }

        RouteCredentialService.Plan plan = credential.plan();
        RouteCredentialService.Snapshot snapshot = credential.snapshot();
        LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
        RouteRecord record = new RouteRecord();
        record.setUserId(userId);
        record.setRouteName(request.getRouteName().trim());
        record.setPreference(plan.appliedPreference());
        record.setStartAreaId(Long.parseLong(credential.input().startAreaId()));
        record.setMaxDuration(credential.input().maxDuration());
        record.setTotalWaitMinutes(plan.totalWaitMinutes());
        record.setTotalWalkMinutes(plan.totalWalkMinutes());
        record.setCrowdCost(plan.crowdCost());
        record.setTotalCost(plan.totalCost());
        record.setComputedAt(LocalDateTime.parse(snapshot.computedAt(), TimeFormats.DATE_TIME_STRICT));
        record.setAlgorithmVersion(snapshot.algorithmVersion());
        record.setGraphVersion(snapshot.graphVersion());
        record.setScenarioId(snapshot.scenarioId());
        record.setDataSource(snapshot.dataSource());
        record.setSaveTokenHash(tokenHash);
        record.setCreateTime(now);

        try {
            routeRecordMapper.insert(record);
        } catch (DuplicateKeyException ex) {
            RouteRecord concurrent = routeRecordMapper.findByUserAndTokenHash(userId, tokenHash);
            if (concurrent != null) {
                return toSaveResult(concurrent, true);
            }
            throw ex;
        }
        if (record.getId() == null) {
            throw new IllegalStateException("路线保存失败");
        }

        for (RouteCredentialService.Stop stop : plan.stops()) {
            RouteItem item = new RouteItem();
            item.setRouteId(record.getId());
            item.setAttractionId(Long.parseLong(stop.attractionId()));
            item.setSequence(stop.sequence());
            item.setWaitMinutes(stop.waitMinutes());
            item.setCrowdLevel(stop.crowdLevel());
            item.setWalkMinutesFromPrevious(stop.walkMinutesFromPrevious());
            item.setDataQuality(stop.dataQuality());
            routeItemMapper.insert(item);
        }
        return new RouteSaveResultVO(
                Long.toString(record.getId()), now.format(TimeFormats.DATE_TIME), false);
    }

    public PageResult<RouteHistoryItemVO> history(RouteHistoryQuery query, long userId) {
        LocalDateTime start = TimeParams.parseRequired("startTime", query.getStartTime());
        LocalDateTime end = TimeParams.parseRequired("endTime", query.getEndTime());
        TimeParams.requireValidRange(start, end);

        IPage<RouteRecord> page = routeRecordMapper.selectHistoryPage(
                query.toPage(SORT_COLUMNS), userId, start, end);
        List<RouteHistoryItemVO> list = new ArrayList<>();
        for (RouteRecord record : page.getRecords()) {
            RouteHistoryItemVO item = new RouteHistoryItemVO();
            item.setId(Long.toString(record.getId()));
            item.setRouteName(record.getRouteName());
            item.setPreference(record.getPreference());
            item.setTotalWaitMinutes(record.getTotalWaitMinutes());
            item.setTotalWalkMinutes(record.getTotalWalkMinutes());
            item.setTotalCost(record.getTotalCost());
            item.setStartAreaId(Long.toString(record.getStartAreaId()));
            item.setMaxDuration(record.getMaxDuration());
            item.setComputedAt(format(record.getComputedAt()));
            item.setCreatedAt(format(record.getCreateTime()));
            item.setCrowdCost(record.getCrowdCost());
            item.setScenarioId(record.getScenarioId());
            item.setDataSource(record.getDataSource());
            item.setAlgorithmVersion(record.getAlgorithmVersion());
            item.setGraphVersion(record.getGraphVersion());
            list.add(item);
        }
        return new PageResult<>(page.getTotal(), list, page.getCurrent(), page.getSize(),
                page.getPages());
    }

    public SavedRouteDetailVO detail(long routeId, long userId) {
        RouteRecord record = routeRecordMapper.findById(routeId);
        if (record == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "路线不存在或已删除");
        }
        if (!Objects.equals(record.getUserId(), userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权查看他人保存的路线");
        }

        SavedRouteDetailVO detail = new SavedRouteDetailVO();
        detail.setId(Long.toString(record.getId()));
        detail.setRouteName(record.getRouteName());
        detail.setPreference(record.getPreference());
        detail.setStartAreaId(Long.toString(record.getStartAreaId()));
        detail.setMaxDuration(record.getMaxDuration());
        detail.setTotalWaitMinutes(record.getTotalWaitMinutes());
        detail.setTotalWalkMinutes(record.getTotalWalkMinutes());
        detail.setCrowdCost(record.getCrowdCost());
        detail.setTotalCost(record.getTotalCost());
        detail.setComputedAt(format(record.getComputedAt()));
        detail.setCreatedAt(format(record.getCreateTime()));
        detail.setScenarioId(record.getScenarioId());
        detail.setDataSource(record.getDataSource());
        detail.setAlgorithmVersion(record.getAlgorithmVersion());
        detail.setGraphVersion(record.getGraphVersion());

        List<SavedRouteDetailVO.SavedRouteStopVO> stops = new ArrayList<>();
        for (RouteItem item : routeItemMapper.selectByRouteId(routeId)) {
            SavedRouteDetailVO.SavedRouteStopVO stop = new SavedRouteDetailVO.SavedRouteStopVO();
            stop.setId(Long.toString(item.getAttractionId()));
            stop.setName(item.getAttractionName() == null
                    ? "项目 " + item.getAttractionId() : item.getAttractionName());
            stop.setAreaId(item.getAreaId() == null ? null : Long.toString(item.getAreaId()));
            stop.setAreaCode(item.getAreaCode());
            stop.setAreaName(item.getAreaName());
            stop.setSequence(item.getSequence());
            stop.setWaitMinutes(item.getWaitMinutes());
            stop.setCrowdLevel(item.getCrowdLevel());
            stop.setWalkMinutesFromPrevious(item.getWalkMinutesFromPrevious());
            stop.setDataQuality(item.getDataQuality());
            applyAvailability(stop, item);
            stops.add(stop);
        }
        detail.setAttractions(stops);
        return detail;
    }

    private void applyAvailability(SavedRouteDetailVO.SavedRouteStopVO stop, RouteItem item) {
        if (item.getAttractionName() == null) {
            stop.setAvailable(false);
            stop.setUnavailableReason("项目记录已不存在");
            return;
        }
        if (Integer.valueOf(1).equals(item.getAttractionDeleted())) {
            stop.setAvailable(false);
            stop.setUnavailableReason("项目已删除，仅保留历史名称");
            return;
        }
        if (!Integer.valueOf(1).equals(item.getAttractionStatus())) {
            stop.setAvailable(false);
            stop.setUnavailableReason("项目当前已关闭");
            return;
        }
        if (Integer.valueOf(1).equals(item.getAreaDeleted())) {
            stop.setAvailable(false);
            stop.setUnavailableReason("所在区域已删除");
            return;
        }
        if (!Integer.valueOf(1).equals(item.getAreaOpen())) {
            stop.setAvailable(false);
            stop.setUnavailableReason("所在区域当前已关闭");
            return;
        }
        stop.setAvailable(true);
        stop.setUnavailableReason(null);
    }

    private void verifyRequestMatchesCredential(RouteSaveRequest request,
                                                RouteCredentialService.Credential credential) {
        RouteCredentialService.Input input = credential.input();
        RouteCredentialService.Plan plan = credential.plan();
        if (!input.startAreaId().equals(request.getStartAreaId())
                || input.maxDuration() != request.getMaxDuration()
                || !plan.appliedPreference().equals(request.getPreference())
                || !credential.snapshot().computedAt().equals(request.getComputedAt().trim())) {
            throw mismatch();
        }
        if (plan.totalWaitMinutes() != request.getTotalWaitMinutes()
                || plan.totalWalkMinutes() != request.getTotalWalkMinutes()
                || !sameCost(plan.totalCost(), request.getTotalCost())
                || (request.getCrowdCost() != null
                && !sameCost(plan.crowdCost(), request.getCrowdCost()))) {
            throw mismatch();
        }
        List<RouteCredentialService.Stop> expected = plan.stops();
        List<RouteSaveRequest.Stop> actual = request.getAttractions();
        if (actual == null || expected.size() != actual.size()) {
            throw mismatch();
        }
        for (int i = 0; i < expected.size(); i++) {
            RouteCredentialService.Stop expectedStop = expected.get(i);
            RouteSaveRequest.Stop actualStop = actual.get(i);
            boolean sameId;
            try {
                sameId = Long.parseLong(actualStop.getAttractionId())
                        == Long.parseLong(expectedStop.attractionId());
            } catch (NumberFormatException ex) {
                sameId = false;
            }
            if (!sameId
                    || !Objects.equals(expectedStop.sequence(), actualStop.getSequence())
                    || (actualStop.getWaitMinutes() != null
                    && !Objects.equals(expectedStop.waitMinutes(), actualStop.getWaitMinutes()))
                    || (actualStop.getCrowdLevel() != null
                    && !Objects.equals(expectedStop.crowdLevel(), actualStop.getCrowdLevel()))) {
                throw mismatch();
            }
        }
    }

    private boolean sameCost(BigDecimal expected, BigDecimal actual) {
        return expected != null && actual != null && expected.compareTo(actual) == 0;
    }

    private BusinessException mismatch() {
        return new BusinessException(ResultCode.BAD_REQUEST,
                "保存内容与推荐快照不一致，请返回结果页重新规划后再保存");
    }

    private RouteSaveResultVO toSaveResult(RouteRecord record, boolean existed) {
        return new RouteSaveResultVO(Long.toString(record.getId()),
                format(record.getCreateTime()), existed);
    }

    private String format(LocalDateTime value) {
        return value == null ? null : value.format(TimeFormats.DATE_TIME);
    }
}
