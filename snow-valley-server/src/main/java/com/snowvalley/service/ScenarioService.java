package com.snowvalley.service;

import com.snowvalley.common.BusinessException;
import com.snowvalley.common.ResultCode;
import com.snowvalley.common.TimeFormats;
import com.snowvalley.dto.ScenarioSwitchRequest;
import com.snowvalley.entity.ParkArea;
import com.snowvalley.entity.ParkAttraction;
import com.snowvalley.entity.ParkInfo;
import com.snowvalley.mapper.CrowdDataMapper;
import com.snowvalley.mapper.ParkAreaMapper;
import com.snowvalley.mapper.ParkAttractionMapper;
import com.snowvalley.mapper.ParkInfoMapper;
import com.snowvalley.mapper.QueueRecordMapper;
import com.snowvalley.vo.ScenarioStateVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 演示场景切换。切换前校验目标场景/来源的数据完备性；
 * 切换时只更新配置与修订号，历史记录全部保留，并在同一事务内按新场景重查预警。
 */
@Service
public class ScenarioService {

    private static final Map<String, String[]> META = new LinkedHashMap<>();

    static {
        META.put("NORMAL", new String[]{"常规工作日", "依据常规工作日演示数据"});
        META.put("WEEKEND_PEAK", new String[]{"周末高峰", "依据周末高峰演示数据"});
        META.put("HOLIDAY_JAM", new String[]{"节假日拥堵", "依据节假日拥堵演示数据"});
    }

    private static final List<String> SWITCHABLE_SOURCES = List.of("MOCK", "MANUAL");

    private final CurrentDataService currentDataService;
    private final ParkInfoMapper parkInfoMapper;
    private final ParkAreaMapper parkAreaMapper;
    private final ParkAttractionMapper parkAttractionMapper;
    private final CrowdDataMapper crowdDataMapper;
    private final QueueRecordMapper queueRecordMapper;
    private final AuditLogService auditLogService;
    private final WarningService warningService;

    public ScenarioService(CurrentDataService currentDataService,
                           ParkInfoMapper parkInfoMapper,
                           ParkAreaMapper parkAreaMapper,
                           ParkAttractionMapper parkAttractionMapper,
                           CrowdDataMapper crowdDataMapper,
                           QueueRecordMapper queueRecordMapper,
                           AuditLogService auditLogService,
                           WarningService warningService) {
        this.currentDataService = currentDataService;
        this.parkInfoMapper = parkInfoMapper;
        this.parkAreaMapper = parkAreaMapper;
        this.parkAttractionMapper = parkAttractionMapper;
        this.crowdDataMapper = crowdDataMapper;
        this.queueRecordMapper = queueRecordMapper;
        this.auditLogService = auditLogService;
        this.warningService = warningService;
    }

    public ScenarioStateVO getState() {
        ParkInfo park = currentDataService.requirePark();
        ScenarioStateVO vo = new ScenarioStateVO();
        vo.setCurrentScenarioId(park.getCurrentScenarioId());
        vo.setCurrentDataSource(park.getCurrentDataSource());
        vo.setScenarioRevision(park.getScenarioRevision());
        vo.setUpdatedAt(park.getUpdateTime() == null ? null
                : park.getUpdateTime().format(TimeFormats.DATE_TIME));

        for (Map.Entry<String, String[]> entry : META.entrySet()) {
            for (String source : SWITCHABLE_SOURCES) {
                ScenarioStateVO.AvailableScenarioVO item = new ScenarioStateVO.AvailableScenarioVO();
                item.setScenarioId(entry.getKey());
                item.setName(entry.getValue()[0]);
                item.setDescription(entry.getValue()[1]);
                item.setDataSource(source);
                item.setRecordCount(crowdDataMapper.countByScenarioAndSource(entry.getKey(), source));
                item.setReady(checkSample(entry.getKey(), source).ready());
                vo.getAvailableScenarios().add(item);
            }
        }
        return vo;
    }

    @Transactional
    public ScenarioStateVO switchScenario(ScenarioSwitchRequest request, long adminId, String ip) {
        ParkInfo park = currentDataService.requirePark();
        String scenarioId = request.getScenarioId();
        String dataSource = request.getDataSource();
        if (scenarioId.equals(park.getCurrentScenarioId())
                && dataSource.equals(park.getCurrentDataSource())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "当前已处于该场景与来源");
        }

        SampleCheck check = checkSample(scenarioId, dataSource);
        if (!check.ready()) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "目标场景数据不完整：" + check.message());
        }

        parkInfoMapper.updateScenario(park.getId(), scenarioId, dataSource);
        auditLogService.recordSuccess(adminId, "SCENARIO_SWITCH", "park_scenario",
                Long.toString(park.getId()), ip);

        ParkInfo updated = currentDataService.requirePark();
        warningService.reevaluateScenario(updated,
                currentDataService.latestCrowdList(scenarioId, dataSource, LocalDateTime.now()));
        return getState();
    }

    private SampleCheck checkSample(String scenarioId, String dataSource) {
        List<ParkArea> areas = parkAreaMapper.selectAllActive();
        List<ParkAttraction> attractions = parkAttractionMapper.selectAllActive();

        Set<Long> reportedAreas = new HashSet<>(crowdDataMapper.selectReportedAreaIds(scenarioId, dataSource));
        Set<Long> reportedAttractions = new HashSet<>(
                queueRecordMapper.selectReportedAttractionIds(scenarioId, dataSource));

        List<String> missing = new ArrayList<>();
        List<String> missingAreaCodes = new ArrayList<>();
        for (ParkArea area : areas) {
            if (!reportedAreas.contains(area.getId())) {
                missingAreaCodes.add(area.getAreaCode());
            }
        }
        List<String> missingAttractionIds = new ArrayList<>();
        for (ParkAttraction attraction : attractions) {
            if (!reportedAttractions.contains(attraction.getId())) {
                missingAttractionIds.add(Long.toString(attraction.getId()));
            }
        }
        if (!missingAreaCodes.isEmpty()) {
            missing.add("缺少区域客流记录：" + String.join("、", missingAreaCodes));
        }
        if (!missingAttractionIds.isEmpty()) {
            missing.add("缺少项目排队记录：" + String.join("、", missingAttractionIds));
        }
        if (areas.isEmpty()) {
            missing.add("没有可用区域");
        }
        if (attractions.isEmpty()) {
            missing.add("没有可用项目");
        }
        return new SampleCheck(missing.isEmpty(), missing.isEmpty() ? "" : String.join("；", missing));
    }

    private record SampleCheck(boolean ready, String message) {
    }
}
