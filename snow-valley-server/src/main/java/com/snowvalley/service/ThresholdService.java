package com.snowvalley.service;

import com.snowvalley.common.BusinessException;
import com.snowvalley.common.ResultCode;
import com.snowvalley.common.TimeFormats;
import com.snowvalley.dto.ThresholdUpdateRequest;
import com.snowvalley.entity.CrowdData;
import com.snowvalley.entity.ParkInfo;
import com.snowvalley.mapper.ParkInfoMapper;
import com.snowvalley.vo.ThresholdConfigVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 预警阈值配置。只允许修改 warning 阈值，颜色分级固定为 0—30 / 31—60 / 61—80 / 81—100。
 * 阈值变化后在同一事务内按当前场景/来源重查预警，可能新建或自动恢复。
 */
@Service
public class ThresholdService {

    private final ParkInfoMapper parkInfoMapper;
    private final CurrentDataService currentDataService;
    private final WarningService warningService;
    private final AuditLogService auditLogService;

    public ThresholdService(ParkInfoMapper parkInfoMapper,
                            CurrentDataService currentDataService,
                            WarningService warningService,
                            AuditLogService auditLogService) {
        this.parkInfoMapper = parkInfoMapper;
        this.currentDataService = currentDataService;
        this.warningService = warningService;
        this.auditLogService = auditLogService;
    }

    public ThresholdConfigVO getConfig() {
        return build(currentDataService.requirePark());
    }

    @Transactional
    public ThresholdConfigVO update(ThresholdUpdateRequest request, long adminId, String ip) {
        if (request.getYellow() >= request.getRed()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "yellow 必须小于 red");
        }
        ParkInfo park = currentDataService.requirePark();
        parkInfoMapper.updateThresholds(park.getId(), request.getYellow(), request.getRed());
        auditLogService.recordSuccess(adminId, "THRESHOLD_UPDATE", "park_info",
                Long.toString(park.getId()), ip);

        ParkInfo updated = currentDataService.requirePark();
        List<CrowdData> latest = currentDataService.latestCrowdList(
                updated.getCurrentScenarioId(), updated.getCurrentDataSource(), LocalDateTime.now());
        warningService.reevaluateScenario(updated, latest);
        return build(updated);
    }

    private ThresholdConfigVO build(ParkInfo park) {
        ThresholdConfigVO vo = new ThresholdConfigVO();
        vo.getWarning().setYellow(park.getThresholdYellow());
        vo.getWarning().setRed(park.getThresholdRed());
        vo.getColorBands().add(new ThresholdConfigVO.ColorBandVO(
                "SMOOTH", 0, 30, "#52C41A"));
        vo.getColorBands().add(new ThresholdConfigVO.ColorBandVO(
                "MODERATE", 31, 60, "#FADB14"));
        vo.getColorBands().add(new ThresholdConfigVO.ColorBandVO(
                "CROWDED", 61, 80, "#FA8C16"));
        vo.getColorBands().add(new ThresholdConfigVO.ColorBandVO(
                "HIGHLY_CROWDED", 81, 100, "#F5222D"));
        vo.setUpdatedAt(park.getUpdateTime() == null
                ? null : park.getUpdateTime().format(TimeFormats.DATE_TIME));
        vo.setNote("预警阈值与热力颜色分级独立配置");
        return vo;
    }
}
