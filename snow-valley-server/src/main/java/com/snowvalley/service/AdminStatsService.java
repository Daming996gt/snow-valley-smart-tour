package com.snowvalley.service;

import com.snowvalley.common.TimeParams;
import com.snowvalley.dto.AreaComparisonRow;
import com.snowvalley.dto.CrowdTrendQuery;
import com.snowvalley.dto.TimeRangeQuery;
import com.snowvalley.entity.ParkInfo;
import com.snowvalley.mapper.CrowdDataMapper;
import com.snowvalley.vo.AreaComparisonItemVO;
import com.snowvalley.vo.CrowdTrendPointVO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 管理端统计分析。
 *
 * <p>口径与数据驾驶舱一致：固定使用“当前场景 + 当前来源”，趋势为时间桶内快照平均值，
 * 不是累计入园人数；区域对比只统计时间范围内有记录的区域，缺失区域不补 0。
 * 时间范围必填，跨度上限 31 天。</p>
 */
@Service
public class AdminStatsService {

    private final CurrentDataService currentDataService;
    private final CrowdQueryService crowdQueryService;
    private final CrowdDataMapper crowdDataMapper;

    public AdminStatsService(CurrentDataService currentDataService,
                             CrowdQueryService crowdQueryService,
                             CrowdDataMapper crowdDataMapper) {
        this.currentDataService = currentDataService;
        this.crowdQueryService = crowdQueryService;
        this.crowdDataMapper = crowdDataMapper;
    }

    public List<CrowdTrendPointVO> trend(CrowdTrendQuery query) {
        return crowdQueryService.trend(query);
    }

    public List<AreaComparisonItemVO> areaComparison(TimeRangeQuery query) {
        ParkInfo park = currentDataService.requirePark();
        LocalDateTime start = TimeParams.parseRequired("startTime", query.getStartTime());
        LocalDateTime end = TimeParams.parseRequired("endTime", query.getEndTime());
        TimeParams.requireValidRange(start, end);

        List<AreaComparisonRow> rows = crowdDataMapper.selectAreaComparison(
                park.getCurrentScenarioId(), park.getCurrentDataSource(), start, end);
        List<AreaComparisonItemVO> result = new ArrayList<>();
        for (AreaComparisonRow row : rows) {
            AreaComparisonItemVO item = new AreaComparisonItemVO();
            item.setAreaId(Long.toString(row.getAreaId()));
            item.setAreaName(row.getAreaName());
            item.setAvgVisitors(row.getAvgVisitors());
            item.setMaxVisitors(row.getMaxVisitors());
            item.setAvgCrowdIndex(row.getAvgCrowdIndex());
            item.setMaxCrowdIndex(row.getMaxCrowdIndex());
            item.setCrowdedRecordCount(row.getCrowdedRecordCount());
            result.add(item);
        }
        return result;
    }
}
