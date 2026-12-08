package com.snowvalley.service;

import com.snowvalley.common.BusinessException;
import com.snowvalley.common.ResultCode;
import com.snowvalley.common.TimeFormats;
import com.snowvalley.entity.CrowdData;
import com.snowvalley.entity.ParkArea;
import com.snowvalley.entity.ParkAttraction;
import com.snowvalley.entity.ParkInfo;
import com.snowvalley.entity.QueueRecord;
import com.snowvalley.mapper.ParkAreaMapper;
import com.snowvalley.mapper.ParkAttractionMapper;
import com.snowvalley.vo.AttractionVO;
import com.snowvalley.vo.CrowdSummaryVO;
import com.snowvalley.vo.HomeOverviewVO;
import com.snowvalley.vo.NoticeVO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 首页聚合。所有动态数据复用 {@link CurrentDataService} 的“当前场景 + 当前来源”选择规则，
 * 区域、项目、客流、排队、公告全部批量查询后在内存拼装，不按项目逐个查库。
 */
@Service
public class HomeService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final int OVERVIEW_NOTICE_LIMIT = 3;
    private static final int OVERVIEW_HOT_LIMIT = 5;
    private static final int HOT_LIMIT_MAX = 10;
    private static final int NOTICE_LIMIT_MAX = 20;
    private static final String SCOPE_OPEN_AREA_SNAPSHOT = "OPEN_AREA_SNAPSHOT";
    private static final String TOTAL_VISITORS_LABEL = "当前场景的区域人数合计";

    private final CurrentDataService currentDataService;
    private final ParkAreaMapper parkAreaMapper;
    private final ParkAttractionMapper parkAttractionMapper;
    private final ParkAssembler parkAssembler;
    private final NoticeService noticeService;
    private final CrowdSnapshotAssembler crowdSnapshotAssembler;

    public HomeService(CurrentDataService currentDataService,
                       ParkAreaMapper parkAreaMapper,
                       ParkAttractionMapper parkAttractionMapper,
                       ParkAssembler parkAssembler,
                       NoticeService noticeService,
                       CrowdSnapshotAssembler crowdSnapshotAssembler) {
        this.currentDataService = currentDataService;
        this.parkAreaMapper = parkAreaMapper;
        this.parkAttractionMapper = parkAttractionMapper;
        this.parkAssembler = parkAssembler;
        this.noticeService = noticeService;
        this.crowdSnapshotAssembler = crowdSnapshotAssembler;
    }

    public HomeOverviewVO overview(String scenarioParam) {
        ParkInfo park = currentDataService.requirePark();
        String scenario = currentDataService.resolveScenario(scenarioParam, park);
        LocalDateTime asOf = LocalDateTime.now(BUSINESS_ZONE);

        List<ParkArea> areas = parkAreaMapper.selectAllActive();
        Map<Long, CrowdData> crowdByArea = currentDataService.latestCrowdByArea(park, scenario, asOf);
        List<ParkAttraction> attractions = parkAttractionMapper.selectAllActive();
        Map<Long, QueueRecord> queueByAttraction = currentDataService.latestQueueByAttraction(
                park, scenario, asOf);

        HomeOverviewVO vo = new HomeOverviewVO();
        vo.setPark(parkAssembler.toParkInfoVO(park));
        vo.setCrowd(toCrowdSummary(park, scenario, areas, crowdByArea, asOf));
        vo.setNotices(noticeService.publishedForHome(OVERVIEW_NOTICE_LIMIT));
        vo.setHotAttractions(buildHotAttractions(park, scenario, attractions, areas, crowdByArea,
                queueByAttraction, OVERVIEW_HOT_LIMIT));
        // 路线算法尚未实现：不返回任何示例路线或硬编码算法卡片，只给出引导入口。
        vo.setRecommendedRoute(null);
        vo.setRouteEntry(routeEntry());
        return vo;
    }

    public List<AttractionVO> hotAttractions(int limit) {
        if (limit < 1 || limit > HOT_LIMIT_MAX) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "limit 必须在 1—10 之间");
        }
        ParkInfo park = currentDataService.requirePark();
        String scenario = park.getCurrentScenarioId();
        LocalDateTime asOf = LocalDateTime.now(BUSINESS_ZONE);

        return buildHotAttractions(park, scenario, parkAttractionMapper.selectAllActive(),
                parkAreaMapper.selectAllActive(),
                currentDataService.latestCrowdByArea(park, scenario, asOf),
                currentDataService.latestQueueByAttraction(park, scenario, asOf), limit);
    }

    public CrowdSummaryVO crowdSummary() {
        ParkInfo park = currentDataService.requirePark();
        String scenario = park.getCurrentScenarioId();
        LocalDateTime asOf = LocalDateTime.now(BUSINESS_ZONE);
        return toCrowdSummary(park, scenario, parkAreaMapper.selectAllActive(),
                currentDataService.latestCrowdByArea(park, scenario, asOf), asOf);
    }

    public List<NoticeVO> notices(int limit) {
        if (limit < 1 || limit > NOTICE_LIMIT_MAX) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "limit 必须在 1—20 之间");
        }
        return noticeService.publishedForHome(limit);
    }

    private CrowdSummaryVO toCrowdSummary(ParkInfo park, String scenario, List<ParkArea> areas,
                                          Map<Long, CrowdData> crowdByArea, LocalDateTime asOf) {
        CrowdSnapshotAssembler.Snapshot snapshot = crowdSnapshotAssembler.compute(areas, crowdByArea);

        CrowdSummaryVO vo = new CrowdSummaryVO();
        vo.setScenarioId(scenario);
        vo.setDataSource(park.getCurrentDataSource());
        vo.setScenarioRevision(park.getScenarioRevision());
        vo.setComputedAt(asOf.format(TimeFormats.DATE_TIME));
        vo.setScope(SCOPE_OPEN_AREA_SNAPSHOT);
        vo.setSnapshotTime(snapshot.snapshotTime());
        vo.setTotalVisitors(snapshot.totalVisitors());
        vo.setTotalVisitorsAvailable(snapshot.totalVisitorsAvailable());
        vo.setTotalVisitorsLabel(TOTAL_VISITORS_LABEL);
        vo.setAvgCrowdIndex(snapshot.avgCrowdIndex());
        vo.setMaxCrowdIndex(snapshot.maxCrowdIndex());
        vo.setCrowdedAreaCount(snapshot.crowdedAreaCount());
        vo.setLevel(snapshot.level());
        vo.setDataAvailable(snapshot.dataAvailable());
        vo.setSnapshotConsistent(snapshot.snapshotConsistent());
        vo.setMissingAreas(snapshot.missingAreas());
        vo.setNote(crowdNote(park, scenario, snapshot));
        return vo;
    }

    private String crowdNote(ParkInfo park, String scenario, CrowdSnapshotAssembler.Snapshot snapshot) {
        StringBuilder note = new StringBuilder("当前为模拟场景 ")
                .append(scenario)
                .append("，数据来源 ")
                .append(park.getCurrentDataSource());
        if (!snapshot.missingAreas().isEmpty()) {
            note.append("；以下开放区域无有效记录：")
                    .append(String.join("、", snapshot.missingAreas()))
                    .append("，区域人数合计不展示");
        } else if (!snapshot.snapshotConsistent()) {
            note.append("；各开放区域快照时间不一致，区域人数合计不展示");
        } else if (snapshot.totalVisitorsAvailable()) {
            note.append("；区域人数为同一快照时刻的开放区域合计，不是累计入园人数");
        } else {
            note.append("；没有可用的开放区域，区域人数合计不展示");
        }
        if (snapshot.coveredAreaCount() > 0
                && (!snapshot.missingAreas().isEmpty() || !snapshot.snapshotConsistent())) {
            note.append("；均值与拥挤计数仅基于已覆盖区域");
        }
        note.append("。");
        return note.toString();
    }

    private List<AttractionVO> buildHotAttractions(ParkInfo park, String scenario,
                                                   List<ParkAttraction> attractions,
                                                   List<ParkArea> areas,
                                                   Map<Long, CrowdData> crowdByArea,
                                                   Map<Long, QueueRecord> queueByAttraction,
                                                   int limit) {
        Map<Long, ParkArea> areaById = new HashMap<>();
        for (ParkArea area : areas) {
            areaById.put(area.getId(), area);
        }

        List<ParkAttraction> candidates = new ArrayList<>();
        for (ParkAttraction attraction : attractions) {
            if (Integer.valueOf(1).equals(attraction.getStatus())) {
                candidates.add(attraction);
            }
        }
        candidates.sort(Comparator
                .comparingInt((ParkAttraction item) ->
                        item.getSortWeight() == null ? 0 : item.getSortWeight())
                .reversed()
                .thenComparing(ParkAttraction::getId));

        List<AttractionVO> result = new ArrayList<>();
        for (ParkAttraction attraction : candidates) {
            if (result.size() >= limit) {
                break;
            }
            ParkArea area = areaById.get(attraction.getAreaId());
            if (area != null) {
                attraction.setAreaCode(area.getAreaCode());
                attraction.setAreaName(area.getAreaName());
            }
            result.add(parkAssembler.toAttractionVO(attraction, park, scenario,
                    crowdByArea.get(attraction.getAreaId()),
                    queueByAttraction.get(attraction.getId())));
        }
        return result;
    }

    private HomeOverviewVO.RouteEntry routeEntry() {
        HomeOverviewVO.RouteEntry entry = new HomeOverviewVO.RouteEntry();
        entry.setAvailable(false);
        entry.setTitle("规划我的路线");
        entry.setActionText("选择起点和想去的项目");
        entry.setNote("首页不展示预设算法结果；完成选择后将调用路线推荐接口实时计算。");
        return entry;
    }
}
