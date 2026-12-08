package com.snowvalley.service;

import com.snowvalley.common.TimeFormats;
import com.snowvalley.entity.CrowdData;
import com.snowvalley.entity.ParkArea;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 首页与驾驶舱共用的“开放区域客流快照”聚合口径。
 * <ul>
 *   <li>只统计 {@code park_area.is_open = 1} 且未删除的区域，关闭区域不参与合计与均值；</li>
 *   <li>输入必须是 {@link CurrentDataService} 选出的当前场景/来源最新记录，本类不再查库，避免 N+1；</li>
 *   <li>区域人数合计仅在“所有开放区域都有记录”且“全部记录属于同一快照时刻”时给出，否则为 null；</li>
 *   <li>人数合计是快照合计，不是累计入园人数。</li>
 * </ul>
 */
@Component
public class CrowdSnapshotAssembler {

    public record LevelDistribution(int smooth, int moderate, int crowded, int highlyCrowded, int unknown) {
    }

    public record Snapshot(int openAreaCount,
                           int coveredAreaCount,
                           String snapshotTime,
                           Integer totalVisitors,
                           boolean totalVisitorsAvailable,
                           Double avgCrowdIndex,
                           Double maxCrowdIndex,
                           int crowdedAreaCount,
                           String level,
                           boolean dataAvailable,
                           List<String> missingAreas,
                           boolean snapshotConsistent,
                           LevelDistribution distribution) {
    }

    public Snapshot compute(List<ParkArea> areas, Map<Long, CrowdData> records) {
        List<ParkArea> openAreas = new ArrayList<>();
        for (ParkArea area : areas) {
            if (Integer.valueOf(1).equals(area.getIsOpen())) {
                openAreas.add(area);
            }
        }

        List<String> missing = new ArrayList<>();
        Set<LocalDateTime> recordTimes = new HashSet<>();
        LocalDateTime latest = null;
        int covered = 0;
        long visitorSum = 0L;
        BigDecimal indexSum = BigDecimal.ZERO;
        BigDecimal maxIndex = null;
        int smooth = 0;
        int moderate = 0;
        int crowded = 0;
        int highlyCrowded = 0;
        int unknown = 0;

        for (ParkArea area : openAreas) {
            CrowdData record = records.get(area.getId());
            if (record == null) {
                missing.add(area.getAreaCode());
                unknown++;
                continue;
            }
            covered++;
            visitorSum += record.getVisitorCount();
            indexSum = indexSum.add(record.getCrowdIndex());
            if (maxIndex == null || record.getCrowdIndex().compareTo(maxIndex) > 0) {
                maxIndex = record.getCrowdIndex();
            }
            if (record.getRecordTime() != null) {
                recordTimes.add(record.getRecordTime());
                if (latest == null || record.getRecordTime().isAfter(latest)) {
                    latest = record.getRecordTime();
                }
            }
            String level = CrowdIndexCalculator.level(
                    CrowdIndexCalculator.levelIndex(record.getCrowdIndex()));
            switch (level) {
                case CrowdIndexCalculator.SMOOTH -> smooth++;
                case CrowdIndexCalculator.MODERATE -> moderate++;
                case CrowdIndexCalculator.CROWDED -> crowded++;
                default -> highlyCrowded++;
            }
        }

        boolean dataAvailable = !openAreas.isEmpty() && missing.isEmpty();
        boolean snapshotConsistent = covered > 0 && recordTimes.size() == 1;
        Integer totalVisitors = (dataAvailable && snapshotConsistent) ? Math.toIntExact(visitorSum) : null;
        Double avgCrowdIndex = covered == 0 ? null
                : indexSum.divide(BigDecimal.valueOf(covered), 2, RoundingMode.HALF_UP).doubleValue();
        Double maxCrowdIndex = maxIndex == null
                ? null : maxIndex.setScale(2, RoundingMode.HALF_UP).doubleValue();
        String level = avgCrowdIndex == null ? null
                : CrowdIndexCalculator.level(CrowdIndexCalculator.levelIndex(
                        BigDecimal.valueOf(avgCrowdIndex)));
        String snapshotTime = latest == null ? null : latest.format(TimeFormats.DATE_TIME);

        return new Snapshot(openAreas.size(), covered, snapshotTime, totalVisitors,
                totalVisitors != null, avgCrowdIndex, maxCrowdIndex, crowded + highlyCrowded,
                level, dataAvailable, missing, snapshotConsistent,
                new LevelDistribution(smooth, moderate, crowded, highlyCrowded, unknown));
    }
}
