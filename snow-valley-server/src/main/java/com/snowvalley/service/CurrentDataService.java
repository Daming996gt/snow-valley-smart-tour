package com.snowvalley.service;

import com.snowvalley.common.BusinessException;
import com.snowvalley.common.ResultCode;
import com.snowvalley.entity.CrowdData;
import com.snowvalley.entity.ParkInfo;
import com.snowvalley.entity.QueueRecord;
import com.snowvalley.mapper.CrowdDataMapper;
import com.snowvalley.mapper.ParkInfoMapper;
import com.snowvalley.mapper.QueueRecordMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 统一“当前数据”选择组件：当前来源、当前场景、未删除、record_time 不晚于查询时刻，
 * 再按 record_time DESC, id DESC 取最新。最新值、首页聚合、预警、驾驶舱与算法必须复用本类。
 */
@Service
public class CurrentDataService {

    public static final Set<String> SCENARIOS = Set.of("NORMAL", "WEEKEND_PEAK", "HOLIDAY_JAM");
    public static final Set<String> SOURCES = Set.of("MOCK", "MANUAL", "DEVICE");
    /** 第一版只允许人工录入 MOCK / MANUAL，DEVICE 仅保留读取兼容。 */
    public static final Set<String> WRITABLE_SOURCES = Set.of("MOCK", "MANUAL");

    private final ParkInfoMapper parkInfoMapper;
    private final CrowdDataMapper crowdDataMapper;
    private final QueueRecordMapper queueRecordMapper;

    public CurrentDataService(ParkInfoMapper parkInfoMapper,
                              CrowdDataMapper crowdDataMapper,
                              QueueRecordMapper queueRecordMapper) {
        this.parkInfoMapper = parkInfoMapper;
        this.crowdDataMapper = crowdDataMapper;
        this.queueRecordMapper = queueRecordMapper;
    }

    public ParkInfo requirePark() {
        ParkInfo park = parkInfoMapper.findCurrent();
        if (park == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "园区信息未初始化");
        }
        return park;
    }

    public String resolveScenario(String requested, ParkInfo park) {
        if (requested == null || requested.isBlank()) {
            return park.getCurrentScenarioId();
        }
        if (!SCENARIOS.contains(requested)) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "scenarioId 只能是 NORMAL、WEEKEND_PEAK 或 HOLIDAY_JAM");
        }
        return requested;
    }

    public Map<Long, CrowdData> latestCrowdByArea(ParkInfo park, String scenarioId, LocalDateTime asOf) {
        Map<Long, CrowdData> result = new HashMap<>();
        for (CrowdData record : crowdDataMapper.selectLatestPerArea(
                scenarioId, park.getCurrentDataSource(), asOf)) {
            result.put(record.getAreaId(), record);
        }
        return result;
    }

    public Map<Long, QueueRecord> latestQueueByAttraction(ParkInfo park, String scenarioId,
                                                          LocalDateTime asOf) {
        Map<Long, QueueRecord> result = new HashMap<>();
        for (QueueRecord record : queueRecordMapper.selectLatestPerAttraction(
                scenarioId, park.getCurrentDataSource(), asOf)) {
            result.put(record.getAttractionId(), record);
        }
        return result;
    }

    public CrowdData latestCrowd(long areaId, String scenarioId, String dataSource, LocalDateTime asOf) {
        return crowdDataMapper.findLatestByArea(areaId, scenarioId, dataSource, asOf);
    }

    public QueueRecord latestQueue(long attractionId, String scenarioId, String dataSource,
                                   LocalDateTime asOf) {
        return queueRecordMapper.findLatestByAttraction(attractionId, scenarioId, dataSource, asOf);
    }

    public List<CrowdData> latestCrowdList(String scenarioId, String dataSource, LocalDateTime asOf) {
        return crowdDataMapper.selectLatestPerArea(scenarioId, dataSource, asOf);
    }
}
