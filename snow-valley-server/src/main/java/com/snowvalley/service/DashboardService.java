package com.snowvalley.service;

import com.snowvalley.common.TimeFormats;
import com.snowvalley.dto.CrowdTrendRow;
import com.snowvalley.entity.CrowdData;
import com.snowvalley.entity.ParkArea;
import com.snowvalley.entity.ParkAttraction;
import com.snowvalley.entity.ParkInfo;
import com.snowvalley.entity.QueueRecord;
import com.snowvalley.entity.WarningRecord;
import com.snowvalley.mapper.CrowdDataMapper;
import com.snowvalley.mapper.ParkAreaMapper;
import com.snowvalley.mapper.ParkAttractionMapper;
import com.snowvalley.mapper.WarningRecordMapper;
import com.snowvalley.vo.CrowdTrendPointVO;
import com.snowvalley.vo.DashboardVO;
import com.snowvalley.vo.WarningVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * 管理端驾驶舱。指标口径见 docs/metrics-dictionary.md：
 * 开放区域快照、开放项目、等待排行、当日预警与有效预警均在此统一计算。
 * 所有查询都是批量查询，不按区域或项目逐个查库。
 */
@Service
public class DashboardService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final String SCOPE = "CURRENT_SCENARIO_OPEN_AREAS";
    private static final String TOTAL_VISITORS_LABEL = "当前场景的区域人数合计";
    private static final String TREND_DATE_FORMAT = "%Y-%m-%d %H:00";
    private static final int WAIT_RANKING_LIMIT = 10;
    private static final int WARNING_LIST_LIMIT = 10;

    private final CurrentDataService currentDataService;
    private final CrowdSnapshotAssembler crowdSnapshotAssembler;
    private final ParkAreaMapper parkAreaMapper;
    private final ParkAttractionMapper parkAttractionMapper;
    private final CrowdDataMapper crowdDataMapper;
    private final WarningRecordMapper warningRecordMapper;
    private final WarningService warningService;

    public DashboardService(CurrentDataService currentDataService,
                            CrowdSnapshotAssembler crowdSnapshotAssembler,
                            ParkAreaMapper parkAreaMapper,
                            ParkAttractionMapper parkAttractionMapper,
                            CrowdDataMapper crowdDataMapper,
                            WarningRecordMapper warningRecordMapper,
                            WarningService warningService) {
        this.currentDataService = currentDataService;
        this.crowdSnapshotAssembler = crowdSnapshotAssembler;
        this.parkAreaMapper = parkAreaMapper;
        this.parkAttractionMapper = parkAttractionMapper;
        this.crowdDataMapper = crowdDataMapper;
        this.warningRecordMapper = warningRecordMapper;
        this.warningService = warningService;
    }

    public DashboardVO get(String scenarioParam) {
        ParkInfo park = currentDataService.requirePark();
        String scenario = currentDataService.resolveScenario(scenarioParam, park);
        String dataSource = park.getCurrentDataSource();
        LocalDateTime asOf = LocalDateTime.now(BUSINESS_ZONE);

        List<ParkArea> areas = parkAreaMapper.selectAllActive();
        Map<Long, CrowdData> crowdByArea = currentDataService.latestCrowdByArea(park, scenario, asOf);
        List<ParkAttraction> attractions = parkAttractionMapper.selectAllActive();
        Map<Long, QueueRecord> queueByAttraction = currentDataService.latestQueueByAttraction(
                park, scenario, asOf);

        CrowdSnapshotAssembler.Snapshot snapshot = crowdSnapshotAssembler.compute(areas, crowdByArea);
        List<WarningRecord> activeWarnings = warningRecordMapper.selectActive(scenario, dataSource);
        LocalDateTime dayStart = LocalDate.now(BUSINESS_ZONE).atStartOfDay();
        int todayWarningCount = warningRecordMapper.countTriggeredBetween(
                scenario, dataSource, dayStart, asOf);

        WaitStats waitStats = waitStats(attractions, queueByAttraction);

        DashboardVO vo = new DashboardVO();
        vo.setScenarioId(scenario);
        vo.setDataSource(dataSource);
        vo.setScenarioRevision(park.getScenarioRevision());
        vo.setComputedAt(asOf.format(TimeFormats.DATE_TIME));
        vo.setScope(SCOPE);
        vo.setSnapshotTime(snapshot.snapshotTime());
        vo.setMissingAreas(snapshot.missingAreas());
        vo.setKpi(kpi(snapshot, waitStats, activeWarnings.size(), todayWarningCount));
        vo.setCrowdDistribution(distribution(snapshot));
        vo.setAreaRanking(areaRanking(areas, crowdByArea));
        vo.setWaitRanking(waitStats.ranking());
        vo.setCrowdTrend(trend(scenario, dataSource, park.getScenarioRevision(), dayStart, asOf));
        vo.setWarningSummary(warningSummary(activeWarnings));
        vo.setWarnings(warningList(activeWarnings));
        vo.setNotes(notes(scenario, dataSource, snapshot, waitStats));
        return vo;
    }

    private DashboardVO.Kpi kpi(CrowdSnapshotAssembler.Snapshot snapshot, WaitStats waitStats,
                                int activeWarningCount, int todayWarningCount) {
        DashboardVO.Kpi kpi = new DashboardVO.Kpi();
        kpi.setTotalVisitors(snapshot.totalVisitors());
        kpi.setTotalVisitorsLabel(TOTAL_VISITORS_LABEL);
        kpi.setAvgCrowdIndex(snapshot.avgCrowdIndex());
        kpi.setCrowdedAreaCount(snapshot.crowdedAreaCount());
        kpi.setOpenAttractionCount(waitStats.openCount());
        kpi.setAvgWaitMinutes(waitStats.average());
        kpi.setActiveWarningCount(activeWarningCount);
        kpi.setTodayWarningCount(todayWarningCount);
        // 首版没有入园事件数据，不把区域快照或历史快照累加成“今日入园人数”。
        kpi.setTodayVisitors(null);
        return kpi;
    }

    private DashboardVO.CrowdDistribution distribution(CrowdSnapshotAssembler.Snapshot snapshot) {
        DashboardVO.CrowdDistribution distribution = new DashboardVO.CrowdDistribution();
        CrowdSnapshotAssembler.LevelDistribution levels = snapshot.distribution();
        distribution.setSmooth(levels.smooth());
        distribution.setModerate(levels.moderate());
        distribution.setCrowded(levels.crowded());
        distribution.setHighlyCrowded(levels.highlyCrowded());
        distribution.setUnknown(levels.unknown());
        return distribution;
    }

    private List<DashboardVO.AreaRankingItem> areaRanking(List<ParkArea> areas,
                                                          Map<Long, CrowdData> crowdByArea) {
        List<DashboardVO.AreaRankingItem> ranking = new ArrayList<>();
        for (ParkArea area : areas) {
            if (!Integer.valueOf(1).equals(area.getIsOpen())) {
                continue;
            }
            CrowdData record = crowdByArea.get(area.getId());
            if (record == null) {
                continue;
            }
            DashboardVO.AreaRankingItem item = new DashboardVO.AreaRankingItem();
            item.setAreaId(Long.toString(area.getId()));
            item.setAreaName(area.getAreaName());
            item.setVisitorCount(record.getVisitorCount());
            item.setCrowdIndex(record.getCrowdIndex().doubleValue());
            item.setCrowdLevel(CrowdIndexCalculator.level(
                    CrowdIndexCalculator.levelIndex(record.getCrowdIndex())));
            ranking.add(item);
        }
        ranking.sort(Comparator
                .comparing(DashboardVO.AreaRankingItem::getVisitorCount,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(DashboardVO.AreaRankingItem::getCrowdIndex,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(item -> Long.parseLong(item.getAreaId())));
        return ranking;
    }

    private WaitStats waitStats(List<ParkAttraction> attractions,
                                Map<Long, QueueRecord> queueByAttraction) {
        List<DashboardVO.WaitRankingItem> ranking = new ArrayList<>();
        int openCount = 0;
        long waitSum = 0L;
        int knownCount = 0;
        for (ParkAttraction attraction : attractions) {
            if (!Integer.valueOf(1).equals(attraction.getStatus())) {
                continue;
            }
            openCount++;
            QueueRecord record = queueByAttraction.get(attraction.getId());
            if (record == null || record.getWaitingMinutes() == null) {
                continue;
            }
            knownCount++;
            waitSum += record.getWaitingMinutes();
            DashboardVO.WaitRankingItem item = new DashboardVO.WaitRankingItem();
            item.setAttractionId(Long.toString(attraction.getId()));
            item.setName(attraction.getName());
            item.setWaitMinutes(record.getWaitingMinutes());
            ranking.add(item);
        }
        ranking.sort(Comparator
                .comparing(DashboardVO.WaitRankingItem::getWaitMinutes,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(item -> Long.parseLong(item.getAttractionId())));
        List<DashboardVO.WaitRankingItem> top = ranking.size() <= WAIT_RANKING_LIMIT
                ? ranking : new ArrayList<>(ranking.subList(0, WAIT_RANKING_LIMIT));
        Double average = knownCount == 0 ? null
                : BigDecimal.valueOf(waitSum)
                        .divide(BigDecimal.valueOf(knownCount), 2, RoundingMode.HALF_UP)
                        .doubleValue();
        return new WaitStats(top, average, knownCount, openCount);
    }

    private List<CrowdTrendPointVO> trend(String scenario, String dataSource, Integer scenarioRevision,
                                          LocalDateTime dayStart, LocalDateTime asOf) {
        List<CrowdTrendRow> rows = crowdDataMapper.selectTrend(
                null, scenario, dataSource, dayStart, asOf, TREND_DATE_FORMAT);
        List<CrowdTrendPointVO> points = new ArrayList<>();
        for (CrowdTrendRow row : rows) {
            CrowdTrendPointVO point = new CrowdTrendPointVO();
            point.setBucket(row.getBucket());
            point.setAreaId(null);
            point.setAvgVisitors(row.getAvgVisitors());
            point.setAvgCrowdIndex(row.getAvgCrowdIndex());
            point.setMaxCrowdIndex(row.getMaxCrowdIndex());
            point.setAggregation("AVG");
            point.setScenarioId(scenario);
            point.setDataSource(dataSource);
            point.setScenarioRevision(scenarioRevision);
            points.add(point);
        }
        return points;
    }

    private DashboardVO.WarningSummary warningSummary(List<WarningRecord> activeWarnings) {
        DashboardVO.WarningSummary summary = new DashboardVO.WarningSummary();
        int unhandled = 0;
        int yellow = 0;
        int red = 0;
        for (WarningRecord warning : activeWarnings) {
            if (Integer.valueOf(0).equals(warning.getStatus())) {
                unhandled++;
            }
            if (WarningService.YELLOW.equals(warning.getLevel())) {
                yellow++;
            } else if (WarningService.RED.equals(warning.getLevel())) {
                red++;
            }
        }
        summary.setUnhandled(unhandled);
        summary.setYellow(yellow);
        summary.setRed(red);
        return summary;
    }

    private List<WarningVO> warningList(List<WarningRecord> activeWarnings) {
        List<WarningVO> list = new ArrayList<>();
        for (WarningRecord warning : activeWarnings) {
            if (list.size() >= WARNING_LIST_LIMIT) {
                break;
            }
            list.add(warningService.toVO(warning));
        }
        return list;
    }

    private List<String> notes(String scenario, String dataSource,
                               CrowdSnapshotAssembler.Snapshot snapshot, WaitStats waitStats) {
        List<String> notes = new ArrayList<>();
        notes.add("今日入园人数暂无数据：当前仅有区域人数快照，不做累计。");
        notes.add("当前为模拟场景 " + scenario + "，数据来源 " + dataSource + "。");
        if (!snapshot.missingAreas().isEmpty()) {
            notes.add("以下开放区域无当前客流数据：" + String.join("、", snapshot.missingAreas())
                    + "；区域人数合计不展示，均值仅基于已覆盖区域。");
        } else if (!snapshot.snapshotConsistent()) {
            notes.add("各开放区域快照时间不一致，区域人数合计不展示；均值仅基于已覆盖区域。");
        } else if (snapshot.totalVisitorsAvailable()) {
            notes.add("区域人数为同一快照时刻的开放区域合计，不是累计入园人数；"
                    + "区域间可能存在通行重叠，合计仅用于演示。");
        } else {
            notes.add("没有可用的开放区域，区域人数合计不展示。");
        }
        if (waitStats.knownCount() < waitStats.openCount()) {
            notes.add((waitStats.openCount() - waitStats.knownCount())
                    + " 个开放项目暂无等待数据，未计入等待排行与平均等待。");
        }
        if (waitStats.ranking().size() >= WAIT_RANKING_LIMIT) {
            notes.add("等待排行仅展示等待时间最长的 " + WAIT_RANKING_LIMIT + " 个开放项目。");
        }
        return notes;
    }

    private record WaitStats(List<DashboardVO.WaitRankingItem> ranking, Double average,
                             int knownCount, int openCount) {
    }
}
