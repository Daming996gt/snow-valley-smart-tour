package com.snowvalley.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.snowvalley.common.BusinessException;
import com.snowvalley.common.PageResult;
import com.snowvalley.common.ResultCode;
import com.snowvalley.common.TimeFormats;
import com.snowvalley.common.TimeParams;
import com.snowvalley.dto.CrowdHistoryQuery;
import com.snowvalley.dto.CrowdTrendQuery;
import com.snowvalley.dto.CrowdTrendRow;
import com.snowvalley.entity.CrowdData;
import com.snowvalley.entity.ParkArea;
import com.snowvalley.entity.ParkAttraction;
import com.snowvalley.entity.ParkInfo;
import com.snowvalley.entity.QueueRecord;
import com.snowvalley.mapper.CrowdDataMapper;
import com.snowvalley.mapper.ParkAreaMapper;
import com.snowvalley.mapper.ParkAttractionMapper;
import com.snowvalley.mapper.QueueRecordMapper;
import com.snowvalley.vo.CrowdAreaVO;
import com.snowvalley.vo.CrowdAreasVO;
import com.snowvalley.vo.CrowdCurrentVO;
import com.snowvalley.vo.CrowdHistoryVO;
import com.snowvalley.vo.CrowdTrendPointVO;
import com.snowvalley.vo.WaitTimeVO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 游客端客流与等待时间查询。所有“当前值”复用 CurrentDataService，
 * 缺失数据返回 null / UNKNOWN / dataAvailable=false，不补 0。
 */
@Service
public class CrowdQueryService {

    private static final Set<String> HISTORY_SORT_COLUMNS = Set.of("record_time", "id");

    private final CurrentDataService currentDataService;
    private final CrowdDataMapper crowdDataMapper;
    private final QueueRecordMapper queueRecordMapper;
    private final ParkAreaMapper parkAreaMapper;
    private final ParkAttractionMapper parkAttractionMapper;

    public CrowdQueryService(CurrentDataService currentDataService,
                             CrowdDataMapper crowdDataMapper,
                             QueueRecordMapper queueRecordMapper,
                             ParkAreaMapper parkAreaMapper,
                             ParkAttractionMapper parkAttractionMapper) {
        this.currentDataService = currentDataService;
        this.crowdDataMapper = crowdDataMapper;
        this.queueRecordMapper = queueRecordMapper;
        this.parkAreaMapper = parkAreaMapper;
        this.parkAttractionMapper = parkAttractionMapper;
    }

    public CrowdCurrentVO getCurrent(String scenarioParam) {
        ParkInfo park = currentDataService.requirePark();
        String scenario = currentDataService.resolveScenario(scenarioParam, park);
        LocalDateTime asOf = LocalDateTime.now();

        List<ParkArea> areas = parkAreaMapper.selectAllActive();
        Map<Long, CrowdData> records = currentDataService.latestCrowdByArea(park, scenario, asOf);

        CrowdCurrentVO vo = new CrowdCurrentVO();
        vo.setScenarioId(scenario);
        vo.setDataSource(park.getCurrentDataSource());
        vo.setScenarioRevision(park.getScenarioRevision());

        List<String> missing = new ArrayList<>();
        int total = 0;
        int known = 0;
        LocalDateTime snapshot = null;
        for (ParkArea area : areas) {
            CrowdData record = records.get(area.getId());
            vo.getAreas().add(toCrowdArea(area, record, park, scenario));
            if (record == null) {
                missing.add(area.getAreaCode());
            } else {
                total += record.getVisitorCount();
                known++;
                if (snapshot == null || record.getRecordTime().isAfter(snapshot)) {
                    snapshot = record.getRecordTime();
                }
            }
        }

        vo.setDataAvailable(!areas.isEmpty() && missing.isEmpty());
        vo.setTotalVisitors(known == 0 ? null : total);
        vo.setSnapshotTime(format(snapshot));
        if (!missing.isEmpty()) {
            vo.getNotes().add("以下区域在当前场景/来源下无有效记录：" + String.join("、", missing)
                    + "；合计仅包含已知区域");
        }
        vo.getNotes().add("区域人数为快照合计，不是累计入园人数");
        return vo;
    }

    public CrowdAreasVO listAreas(String scenarioParam) {
        ParkInfo park = currentDataService.requirePark();
        String scenario = currentDataService.resolveScenario(scenarioParam, park);
        LocalDateTime asOf = LocalDateTime.now();

        List<ParkArea> areas = parkAreaMapper.selectAllActive();
        Map<Long, CrowdData> records = currentDataService.latestCrowdByArea(park, scenario, asOf);

        CrowdAreasVO vo = new CrowdAreasVO();
        vo.setScenarioId(scenario);
        vo.setDataSource(park.getCurrentDataSource());
        vo.setScenarioRevision(park.getScenarioRevision());

        List<String> missing = new ArrayList<>();
        LocalDateTime snapshot = null;
        for (ParkArea area : areas) {
            CrowdData record = records.get(area.getId());
            vo.getAreas().add(toCrowdArea(area, record, park, scenario));
            if (record == null) {
                missing.add(area.getAreaCode());
            } else if (snapshot == null || record.getRecordTime().isAfter(snapshot)) {
                snapshot = record.getRecordTime();
            }
        }
        vo.setDataAvailable(!areas.isEmpty() && missing.isEmpty());
        vo.setSnapshotTime(format(snapshot));
        if (!missing.isEmpty()) {
            vo.getNotes().add("以下区域在当前场景/来源下无有效记录：" + String.join("、", missing));
        }
        return vo;
    }

    public CrowdAreaVO getArea(long areaId, String scenarioParam) {
        ParkInfo park = currentDataService.requirePark();
        String scenario = currentDataService.resolveScenario(scenarioParam, park);
        ParkArea area = parkAreaMapper.findById(areaId);
        if (area == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "区域不存在");
        }
        CrowdData record = currentDataService.latestCrowd(
                areaId, scenario, park.getCurrentDataSource(), LocalDateTime.now());
        return toCrowdArea(area, record, park, scenario);
    }

    public PageResult<CrowdHistoryVO> history(CrowdHistoryQuery query) {
        ParkInfo park = currentDataService.requirePark();
        String scenario = currentDataService.resolveScenario(query.getScenarioId(), park);
        String dataSource = resolveDataSource(query.getDataSource(), park);
        LocalDateTime start = TimeParams.parseRequired("startTime", query.getStartTime());
        LocalDateTime end = TimeParams.parseRequired("endTime", query.getEndTime());
        TimeParams.requireValidRange(start, end);

        Long areaId = query.getAreaId() == null ? null : Long.valueOf(query.getAreaId());
        Page<CrowdData> page = query.toPage(HISTORY_SORT_COLUMNS);
        if (query.getSortBy() == null || query.getSortBy().isBlank()) {
            page.addOrder(OrderItem.desc("record_time"));
            page.addOrder(OrderItem.desc("id"));
        }
        IPage<CrowdData> result = crowdDataMapper.selectHistoryPage(
                page, areaId, scenario, dataSource, start, end);

        List<CrowdHistoryVO> list = result.getRecords().stream()
                .map(this::toHistory)
                .collect(Collectors.toList());
        return new PageResult<>(result.getTotal(), list, result.getCurrent(), result.getSize(),
                result.getPages());
    }

    public List<CrowdTrendPointVO> trend(CrowdTrendQuery query) {
        ParkInfo park = currentDataService.requirePark();
        String dataSource = park.getCurrentDataSource();
        LocalDateTime start = TimeParams.parseRequired("startTime", query.getStartTime());
        LocalDateTime end = TimeParams.parseRequired("endTime", query.getEndTime());
        TimeParams.requireValidRange(start, end);

        Long areaId = query.getAreaId() == null ? null : Long.valueOf(query.getAreaId());
        boolean hourly = !"day".equalsIgnoreCase(query.getGranularity());
        String dateFormat = hourly ? "%Y-%m-%d %H:00" : "%Y-%m-%d";
        List<CrowdTrendRow> rows = crowdDataMapper.selectTrend(
                areaId, park.getCurrentScenarioId(), dataSource, start, end, dateFormat);

        List<CrowdTrendPointVO> result = new ArrayList<>();
        for (CrowdTrendRow row : rows) {
            CrowdTrendPointVO point = new CrowdTrendPointVO();
            point.setBucket(row.getBucket());
            point.setAreaId(query.getAreaId());
            point.setAvgVisitors(row.getAvgVisitors());
            point.setAvgCrowdIndex(row.getAvgCrowdIndex());
            point.setMaxCrowdIndex(row.getMaxCrowdIndex());
            point.setAggregation("AVG");
            point.setScenarioId(park.getCurrentScenarioId());
            point.setDataSource(dataSource);
            point.setScenarioRevision(park.getScenarioRevision());
            result.add(point);
        }
        return result;
    }

    public WaitTimeVO getWaitTime(long attractionId) {
        ParkInfo park = currentDataService.requirePark();
        ParkAttraction attraction = parkAttractionMapper.findById(attractionId);
        if (attraction == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "项目不存在");
        }
        QueueRecord record = currentDataService.latestQueue(
                attractionId, park.getCurrentScenarioId(), park.getCurrentDataSource(),
                LocalDateTime.now());

        WaitTimeVO vo = new WaitTimeVO();
        vo.setAttractionId(Long.toString(attractionId));
        vo.setDataSource(park.getCurrentDataSource());
        vo.setScenarioId(park.getCurrentScenarioId());
        vo.setScenarioRevision(park.getScenarioRevision());
        if (record == null) {
            vo.setWaitMinutes(null);
            vo.setDataQuality("UNKNOWN");
            vo.setDataAvailable(false);
            vo.setRecordTime(null);
        } else {
            vo.setWaitMinutes(record.getWaitingMinutes());
            vo.setDataQuality("KNOWN");
            vo.setDataAvailable(true);
            vo.setRecordTime(format(record.getRecordTime()));
        }
        return vo;
    }

    public CrowdAreaVO toCrowdArea(ParkArea area, CrowdData record, ParkInfo park, String scenarioId) {
        CrowdAreaVO vo = new CrowdAreaVO();
        vo.setAreaId(Long.toString(area.getId()));
        vo.setAreaCode(area.getAreaCode());
        vo.setAreaName(area.getAreaName());
        vo.setDataSource(park.getCurrentDataSource());
        vo.setScenarioId(scenarioId);
        vo.setScenarioRevision(park.getScenarioRevision());
        if (record == null) {
            vo.setVisitorCount(null);
            vo.setCrowdIndex(null);
            vo.setCrowdLevelIndex(null);
            vo.setCrowdLevel(null);
            vo.setDataQuality("UNKNOWN");
            vo.setDataAvailable(false);
            vo.setRecordTime(null);
        } else {
            int levelIndex = CrowdIndexCalculator.levelIndex(record.getCrowdIndex());
            vo.setVisitorCount(record.getVisitorCount());
            vo.setCrowdIndex(record.getCrowdIndex().doubleValue());
            vo.setCrowdLevelIndex(levelIndex);
            vo.setCrowdLevel(CrowdIndexCalculator.level(levelIndex));
            vo.setDataQuality("KNOWN");
            vo.setDataAvailable(true);
            vo.setRecordTime(format(record.getRecordTime()));
        }
        return vo;
    }

    public CrowdHistoryVO toHistory(CrowdData record) {
        CrowdHistoryVO vo = new CrowdHistoryVO();
        vo.setId(Long.toString(record.getId()));
        vo.setAreaId(Long.toString(record.getAreaId()));
        vo.setAreaCode(record.getAreaCode());
        vo.setAreaName(record.getAreaName());
        vo.setVisitorCount(record.getVisitorCount());
        int levelIndex = CrowdIndexCalculator.levelIndex(record.getCrowdIndex());
        vo.setCrowdIndex(record.getCrowdIndex().doubleValue());
        vo.setCrowdLevelIndex(levelIndex);
        vo.setCrowdLevel(CrowdIndexCalculator.level(levelIndex));
        vo.setDataSource(record.getDataSource());
        vo.setScenarioId(record.getScenarioId());
        vo.setRecordTime(format(record.getRecordTime()));
        vo.setCreatedBy(record.getCreatedBy());
        return vo;
    }

    private String resolveDataSource(String requested, ParkInfo park) {
        if (requested == null || requested.isBlank()) {
            return park.getCurrentDataSource();
        }
        if (!CurrentDataService.SOURCES.contains(requested)) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "dataSource 只能是 MOCK、MANUAL 或 DEVICE");
        }
        return requested;
    }

    private String format(LocalDateTime value) {
        return value == null ? null : value.format(TimeFormats.DATE_TIME);
    }
}
