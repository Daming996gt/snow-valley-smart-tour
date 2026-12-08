package com.snowvalley.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.snowvalley.common.BusinessException;
import com.snowvalley.common.PageResult;
import com.snowvalley.common.ResultCode;
import com.snowvalley.common.TimeFormats;
import com.snowvalley.common.TimeParams;
import com.snowvalley.dto.AdminCrowdQuery;
import com.snowvalley.dto.AdminQueueQuery;
import com.snowvalley.dto.CrowdReportRequest;
import com.snowvalley.dto.QueueReportRequest;
import com.snowvalley.entity.CrowdData;
import com.snowvalley.entity.ParkArea;
import com.snowvalley.entity.ParkAttraction;
import com.snowvalley.entity.ParkInfo;
import com.snowvalley.entity.QueueRecord;
import com.snowvalley.mapper.CrowdDataMapper;
import com.snowvalley.mapper.ParkAreaMapper;
import com.snowvalley.mapper.ParkAttractionMapper;
import com.snowvalley.mapper.QueueRecordMapper;
import com.snowvalley.vo.CrowdHistoryVO;
import com.snowvalley.vo.CrowdReportResultVO;
import com.snowvalley.vo.QueueRecordVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 管理端客流与排队录入。
 * 录入时间规则：缺省为当前时间；不允许晚于当前时间 60 秒；不允许早于 31 天前。
 * 早于已有最新记录的补录会保存，但不会改变当前值，也不参与预警判定。
 */
@Service
public class CrowdAdminService {

    private static final Set<String> RECORD_SORT_COLUMNS = Set.of("record_time", "id");

    private final CurrentDataService currentDataService;
    private final CrowdQueryService crowdQueryService;
    private final CrowdDataMapper crowdDataMapper;
    private final QueueRecordMapper queueRecordMapper;
    private final ParkAreaMapper parkAreaMapper;
    private final ParkAttractionMapper parkAttractionMapper;
    private final WarningService warningService;
    private final AuditLogService auditLogService;

    public CrowdAdminService(CurrentDataService currentDataService,
                             CrowdQueryService crowdQueryService,
                             CrowdDataMapper crowdDataMapper,
                             QueueRecordMapper queueRecordMapper,
                             ParkAreaMapper parkAreaMapper,
                             ParkAttractionMapper parkAttractionMapper,
                             WarningService warningService,
                             AuditLogService auditLogService) {
        this.currentDataService = currentDataService;
        this.crowdQueryService = crowdQueryService;
        this.crowdDataMapper = crowdDataMapper;
        this.queueRecordMapper = queueRecordMapper;
        this.parkAreaMapper = parkAreaMapper;
        this.parkAttractionMapper = parkAttractionMapper;
        this.warningService = warningService;
        this.auditLogService = auditLogService;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CrowdReportResultVO createCrowd(CrowdReportRequest request, long adminId, String ip) {
        ParkInfo park = currentDataService.requirePark();
        long areaId = Long.parseLong(request.getAreaId());
        ParkArea area = parkAreaMapper.findById(areaId);
        if (area == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "areaId 不存在或已删除");
        }
        String dataSource = requireWritableSource(request.getDataSource());
        String scenario = currentDataService.resolveScenario(request.getScenarioId(), park);
        LocalDateTime recordTime = resolveRecordTime(request.getRecordTime());
        CrowdIndexCalculator.IndexResult index = CrowdIndexCalculator.calculate(
                request.getVisitorCount(), area.getCapacity());

        // 先取得区域排他锁，再插入带 area_id 外键的客流记录。
        // 顺序反过来会让两个事务先持外键共享锁、再升级排他锁而死锁。
        parkAreaMapper.lockById(areaId);
        CrowdData latest = crowdDataMapper.findLatestByArea(
                areaId, scenario, dataSource, LocalDateTime.now());
        boolean backfill = latest != null && recordTime.isBefore(latest.getRecordTime());

        CrowdData record = new CrowdData();
        record.setAreaId(areaId);
        record.setVisitorCount(request.getVisitorCount());
        record.setCrowdIndex(index.rawIndex());
        record.setCrowdLevel(index.level());
        record.setDataSource(dataSource);
        record.setScenarioId(scenario);
        record.setRecordTime(recordTime);
        record.setCreatedBy("admin:" + adminId);
        crowdDataMapper.insert(record);

        auditLogService.recordSuccess(adminId, "CROWD_CREATE", "crowd_data",
                Long.toString(record.getId()), ip);

        CrowdReportResultVO result = new CrowdReportResultVO();
        result.setRecordId(Long.toString(record.getId()));
        result.setAreaId(Long.toString(areaId));
        result.setVisitorCount(record.getVisitorCount());
        result.setCrowdIndex(index.rawIndex().doubleValue());
        result.setCrowdLevelIndex(index.levelIndex());
        result.setCrowdLevel(index.level());
        result.setRecordTime(format(recordTime));
        result.setScenarioId(scenario);
        result.setDataSource(dataSource);
        result.setScenarioRevision(park.getScenarioRevision());
        result.setBackfill(backfill);
        result.setWarningCreated(false);

        if (!backfill) {
            WarningService.Evaluation evaluation = warningService.evaluateCrowd(
                    record, area.getAreaCode(), area.getAreaName(), park);
            result.setWarning(evaluation.warning());
            result.setWarningCreated(evaluation.created());
        }
        return result;
    }

    public PageResult<CrowdHistoryVO> listCrowd(AdminCrowdQuery query) {
        LocalDateTime start = TimeParams.parseOptional("startTime", query.getStartTime());
        LocalDateTime end = TimeParams.parseOptional("endTime", query.getEndTime());
        if ((start == null) != (end == null)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "startTime 与 endTime 必须同时提供");
        }
        if (start != null) {
            TimeParams.requireValidRange(start, end);
        }

        Long areaId = query.getAreaId() == null ? null : Long.valueOf(query.getAreaId());
        Page<CrowdData> page = query.toPage(RECORD_SORT_COLUMNS);
        if (query.getSortBy() == null || query.getSortBy().isBlank()) {
            page.addOrder(OrderItem.desc("record_time"));
            page.addOrder(OrderItem.desc("id"));
        }
        IPage<CrowdData> result = crowdDataMapper.selectHistoryPage(
                page, areaId, query.getScenarioId(), query.getDataSource(), start, end);
        List<CrowdHistoryVO> list = new ArrayList<>();
        for (CrowdData record : result.getRecords()) {
            list.add(crowdQueryService.toHistory(record));
        }
        return new PageResult<>(result.getTotal(), list, result.getCurrent(), result.getSize(),
                result.getPages());
    }

    @Transactional
    public QueueRecordVO createQueue(QueueReportRequest request, long adminId, String ip) {
        ParkInfo park = currentDataService.requirePark();
        long attractionId = Long.parseLong(request.getAttractionId());
        ParkAttraction attraction = parkAttractionMapper.findById(attractionId);
        if (attraction == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "attractionId 不存在或已删除");
        }
        String dataSource = requireWritableSource(request.getDataSource());
        String scenario = currentDataService.resolveScenario(request.getScenarioId(), park);
        LocalDateTime recordTime = resolveRecordTime(request.getRecordTime());
        QueueRecord latest = queueRecordMapper.findLatestByAttraction(
                attractionId, scenario, dataSource, LocalDateTime.now());
        boolean backfill = latest != null && recordTime.isBefore(latest.getRecordTime());

        QueueRecord record = new QueueRecord();
        record.setAttractionId(attractionId);
        record.setWaitingMinutes(request.getWaitingMinutes());
        record.setDataSource(dataSource);
        record.setScenarioId(scenario);
        record.setRecordTime(recordTime);
        record.setCreatedBy("admin:" + adminId);
        queueRecordMapper.insert(record);

        auditLogService.recordSuccess(adminId, "QUEUE_CREATE", "queue_record",
                Long.toString(record.getId()), ip);

        record.setAttractionName(attraction.getName());
        QueueRecordVO vo = toQueueVO(record, park);
        // 早于已有最新记录时仅作为历史补录保存，不改变当前排队与算法输入。
        vo.setBackfill(backfill);
        return vo;
    }

    public PageResult<QueueRecordVO> listQueue(AdminQueueQuery query) {
        LocalDateTime start = TimeParams.parseOptional("startTime", query.getStartTime());
        LocalDateTime end = TimeParams.parseOptional("endTime", query.getEndTime());
        if ((start == null) != (end == null)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "startTime 与 endTime 必须同时提供");
        }
        if (start != null) {
            TimeParams.requireValidRange(start, end);
        }

        Long attractionId = query.getAttractionId() == null ? null : Long.valueOf(query.getAttractionId());
        Page<QueueRecord> page = query.toPage(RECORD_SORT_COLUMNS);
        if (query.getSortBy() == null || query.getSortBy().isBlank()) {
            page.addOrder(OrderItem.desc("record_time"));
            page.addOrder(OrderItem.desc("id"));
        }
        IPage<QueueRecord> result = queueRecordMapper.selectHistoryPage(
                page, attractionId, null, null, start, end);

        ParkInfo park = currentDataService.requirePark();
        List<QueueRecordVO> list = new ArrayList<>();
        for (QueueRecord record : result.getRecords()) {
            list.add(toQueueVO(record, park));
        }
        return new PageResult<>(result.getTotal(), list, result.getCurrent(), result.getSize(),
                result.getPages());
    }

    private QueueRecordVO toQueueVO(QueueRecord record, ParkInfo park) {
        QueueRecordVO vo = new QueueRecordVO();
        vo.setId(Long.toString(record.getId()));
        vo.setAttractionId(Long.toString(record.getAttractionId()));
        vo.setAttractionName(record.getAttractionName());
        vo.setWaitingMinutes(record.getWaitingMinutes());
        vo.setDataSource(record.getDataSource());
        vo.setScenarioId(record.getScenarioId());
        vo.setScenarioRevision(park.getScenarioRevision());
        vo.setRecordTime(format(record.getRecordTime()));
        vo.setCreatedBy(record.getCreatedBy());
        return vo;
    }

    private String requireWritableSource(String dataSource) {
        if (!CurrentDataService.WRITABLE_SOURCES.contains(dataSource)) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "第一版只允许录入 MOCK 或 MANUAL 来源");
        }
        return dataSource;
    }

    private LocalDateTime resolveRecordTime(String raw) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime value = TimeParams.parseOptional("recordTime", raw);
        if (value == null) {
            // DATETIME(0) 会对小数秒四舍五入，统一截断到秒，避免记录被舍入到“未来”而选不中。
            return now.withNano(0);
        }
        if (value.isAfter(now.plusSeconds(60))) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "recordTime 不能晚于当前时间");
        }
        if (value.isBefore(now.minusDays(31))) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "recordTime 不能早于 31 天前");
        }
        return value.withNano(0);
    }

    private String format(LocalDateTime value) {
        return value == null ? null : value.format(TimeFormats.DATE_TIME);
    }
}
