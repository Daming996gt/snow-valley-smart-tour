package com.snowvalley.service;

import com.snowvalley.common.TimeFormats;
import com.snowvalley.entity.CrowdData;
import com.snowvalley.entity.ParkArea;
import com.snowvalley.entity.ParkAttraction;
import com.snowvalley.entity.ParkInfo;
import com.snowvalley.entity.QueueRecord;
import com.snowvalley.vo.AdminAreaVO;
import com.snowvalley.vo.AdminAttractionVO;
import com.snowvalley.vo.AreaDetailVO;
import com.snowvalley.vo.AreaVO;
import com.snowvalley.vo.AttractionDetailVO;
import com.snowvalley.vo.AttractionVO;
import com.snowvalley.vo.ParkInfoVO;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 实体到 VO 的转换。动态客流/排队字段由调用方传入统一“当前记录”，
 * 无记录时保留 null 与 UNKNOWN，不补 0。
 */
@Component
public class ParkAssembler {

    private static final String NOTE = "静态项目信息；等待时间为当前场景/来源的最新快照，由统一的当前数据查询提供。";

    public ParkInfoVO toParkInfoVO(ParkInfo park) {
        ParkInfoVO vo = new ParkInfoVO();
        vo.setId(Long.toString(park.getId()));
        vo.setParkName(park.getParkName());
        vo.setDescription(park.getDescription());
        vo.setCoverUrl(park.getCoverUrl());
        vo.setOpenStatus(park.getOpenStatus());
        vo.setCurrentScenarioId(park.getCurrentScenarioId());
        vo.setCurrentDataSource(park.getCurrentDataSource());
        vo.setMapConfigVersion(park.getMapConfigVersion());
        vo.setScenarioRevision(park.getScenarioRevision());
        return vo;
    }

    public AreaVO toAreaVO(ParkArea area, ParkInfo park, String scenarioId, CrowdData crowd) {
        AreaVO vo = new AreaVO();
        fillArea(vo, area, park, scenarioId, crowd);
        return vo;
    }

    public AdminAreaVO toAdminAreaVO(ParkArea area, ParkInfo park, String scenarioId, CrowdData crowd) {
        AdminAreaVO vo = new AdminAreaVO();
        fillArea(vo, area, park, scenarioId, crowd);
        vo.setCreateTime(format(area.getCreateTime()));
        vo.setUpdateTime(format(area.getUpdateTime()));
        return vo;
    }

    public AreaDetailVO toAreaDetailVO(ParkArea area, ParkInfo park, String scenarioId, CrowdData crowd) {
        AreaDetailVO vo = new AreaDetailVO();
        fillArea(vo, area, park, scenarioId, crowd);
        return vo;
    }

    public AttractionVO toAttractionVO(ParkAttraction attraction, ParkInfo park, String scenarioId,
                                       CrowdData areaCrowd, QueueRecord queue) {
        AttractionVO vo = new AttractionVO();
        fillAttraction(vo, attraction, park, scenarioId, areaCrowd, queue);
        return vo;
    }

    public AttractionDetailVO toAttractionDetailVO(ParkAttraction attraction, ParkInfo park,
                                                   String scenarioId, CrowdData areaCrowd,
                                                   QueueRecord queue) {
        AttractionDetailVO vo = new AttractionDetailVO();
        fillAttraction(vo, attraction, park, scenarioId, areaCrowd, queue);
        vo.setDescription(attraction.getDescription());
        vo.setNote(NOTE);
        return vo;
    }

    public AdminAttractionVO toAdminAttractionVO(ParkAttraction attraction, ParkInfo park,
                                                 String scenarioId, CrowdData areaCrowd,
                                                 QueueRecord queue) {
        AdminAttractionVO vo = new AdminAttractionVO();
        fillAttraction(vo, attraction, park, scenarioId, areaCrowd, queue);
        vo.setDescription(attraction.getDescription());
        vo.setCreateTime(format(attraction.getCreateTime()));
        vo.setUpdateTime(format(attraction.getUpdateTime()));
        return vo;
    }

    public String format(LocalDateTime value) {
        return value == null ? null : value.format(TimeFormats.DATE_TIME);
    }

    private void fillArea(AreaVO vo, ParkArea area, ParkInfo park, String scenarioId, CrowdData crowd) {
        vo.setId(Long.toString(area.getId()));
        vo.setAreaCode(area.getAreaCode());
        vo.setAreaName(area.getAreaName());
        vo.setCenterX(area.getCenterX());
        vo.setCenterY(area.getCenterY());
        vo.setCapacity(area.getCapacity());
        vo.setIsOpen(area.getIsOpen());
        vo.setDescription(area.getDescription());
        vo.setDataSource(park.getCurrentDataSource());
        vo.setScenarioId(scenarioId);
        vo.setScenarioRevision(park.getScenarioRevision());
        if (crowd == null) {
            vo.setVisitorCount(null);
            vo.setCrowdIndex(null);
            vo.setCrowdLevelIndex(null);
            vo.setCrowdLevel(null);
            vo.setDataQuality("UNKNOWN");
            vo.setDataAvailable(false);
            vo.setRecordTime(null);
        } else {
            int levelIndex = CrowdIndexCalculator.levelIndex(crowd.getCrowdIndex());
            vo.setVisitorCount(crowd.getVisitorCount());
            vo.setCrowdIndex(crowd.getCrowdIndex().doubleValue());
            vo.setCrowdLevelIndex(levelIndex);
            vo.setCrowdLevel(CrowdIndexCalculator.level(levelIndex));
            vo.setDataQuality("KNOWN");
            vo.setDataAvailable(true);
            vo.setRecordTime(format(crowd.getRecordTime()));
        }
    }

    private void fillAttraction(AttractionVO vo, ParkAttraction attraction, ParkInfo park,
                                String scenarioId, CrowdData areaCrowd, QueueRecord queue) {
        vo.setId(Long.toString(attraction.getId()));
        vo.setAreaId(Long.toString(attraction.getAreaId()));
        vo.setAreaCode(attraction.getAreaCode());
        vo.setAreaName(attraction.getAreaName());
        vo.setName(attraction.getName());
        vo.setCategory(attraction.getCategory());
        vo.setImageUrl(attraction.getImageUrl());
        vo.setPosX(attraction.getPosX());
        vo.setPosY(attraction.getPosY());
        vo.setStatus(attraction.getStatus());
        vo.setSortWeight(attraction.getSortWeight());
        vo.setIsFavorite(false);
        vo.setDataSource(park.getCurrentDataSource());
        vo.setScenarioId(scenarioId);
        vo.setScenarioRevision(park.getScenarioRevision());

        if (areaCrowd == null) {
            vo.setCrowdLevel(null);
            vo.setCrowdIndex(null);
        } else {
            int levelIndex = CrowdIndexCalculator.levelIndex(areaCrowd.getCrowdIndex());
            vo.setCrowdLevel(CrowdIndexCalculator.level(levelIndex));
            vo.setCrowdIndex(areaCrowd.getCrowdIndex().doubleValue());
        }

        if (queue == null) {
            vo.setWaitMinutes(null);
            vo.setDataQuality("UNKNOWN");
            vo.setDataAvailable(false);
        } else {
            vo.setWaitMinutes(queue.getWaitingMinutes());
            vo.setDataQuality("KNOWN");
            vo.setDataAvailable(true);
        }
        vo.setRecordTime(format(latest(areaCrowd == null ? null : areaCrowd.getRecordTime(),
                queue == null ? null : queue.getRecordTime())));
    }

    private LocalDateTime latest(LocalDateTime first, LocalDateTime second) {
        if (first == null) {
            return second;
        }
        if (second == null) {
            return first;
        }
        return first.isAfter(second) ? first : second;
    }
}
