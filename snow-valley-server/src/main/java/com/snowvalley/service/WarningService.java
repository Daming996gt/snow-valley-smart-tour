package com.snowvalley.service;

import com.snowvalley.common.TimeFormats;
import com.snowvalley.entity.CrowdData;
import com.snowvalley.entity.ParkInfo;
import com.snowvalley.entity.WarningRecord;
import com.snowvalley.mapper.ParkAreaMapper;
import com.snowvalley.mapper.SystemNoticeMapper;
import com.snowvalley.mapper.WarningRecordMapper;
import com.snowvalley.vo.WarningVO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 预警状态机（D12）：
 * <ul>
 *   <li>同一区域 + 场景 + 来源只保留最新一条超限过程（episode），用区域行锁 + 当前读串行化并发上报；</li>
 *   <li>同级重复只刷新最近超限时间与指数，人工确认后仍持续超限也不立即重建；</li>
 *   <li>升级/降级关闭旧过程并新建，关闭原因写入 handle_reason；</li>
 *   <li>指数恢复（低于黄色阈值）自动关闭并写 resolved_time，同时停止展示关联的自动引导公告；</li>
 *   <li>恢复后再次超限才新建新的未处理预警。</li>
 * </ul>
 * 只有参与当前判定的最新记录会进入本服务，历史补录不会改写当前预警。
 */
@Service
public class WarningService {

    static final String YELLOW = "YELLOW";
    static final String RED = "RED";

    private final WarningRecordMapper warningRecordMapper;
    private final ParkAreaMapper parkAreaMapper;
    private final SystemNoticeMapper systemNoticeMapper;

    public WarningService(WarningRecordMapper warningRecordMapper,
                          ParkAreaMapper parkAreaMapper,
                          SystemNoticeMapper systemNoticeMapper) {
        this.warningRecordMapper = warningRecordMapper;
        this.parkAreaMapper = parkAreaMapper;
        this.systemNoticeMapper = systemNoticeMapper;
    }

    public record Evaluation(WarningVO warning, boolean created) {
    }

    public Evaluation evaluateCrowd(CrowdData record, String areaCode, String areaName, ParkInfo park) {
        parkAreaMapper.lockById(record.getAreaId());
        int levelIndex = CrowdIndexCalculator.levelIndex(record.getCrowdIndex());
        String desired = desiredLevel(levelIndex, park);

        WarningRecord latest = warningRecordMapper.selectLatestEpisodeForUpdate(
                record.getAreaId(), record.getScenarioId(), record.getDataSource());
        if (latest != null) {
            latest.setAreaCode(areaCode);
            latest.setAreaName(areaName);
        }
        LocalDateTime observed = record.getRecordTime();

        if (latest == null) {
            if (desired == null) {
                return new Evaluation(null, false);
            }
            return new Evaluation(toVO(insert(record, areaCode, areaName, desired)), true);
        }

        boolean open = latest.getResolvedTime() == null;
        if (!open) {
            if (desired == null) {
                return new Evaluation(null, false);
            }
            return new Evaluation(toVO(insert(record, areaCode, areaName, desired)), true);
        }

        if (desired == null) {
            LocalDateTime now = LocalDateTime.now();
            latest.setStatus(1);
            if (latest.getHandledTime() == null) {
                latest.setHandledTime(now);
            }
            latest.setResolvedTime(now);
            latest.setHandleReason(appendReason(latest.getHandleReason(), "指数恢复，系统自动关闭"));
            latest.setCrowdIndex(record.getCrowdIndex());
            warningRecordMapper.updateLifecycle(latest);
            systemNoticeMapper.unpublishByWarningId(latest.getId());
            return new Evaluation(null, false);
        }

        if (latest.getLevel().equals(desired)) {
            LocalDateTime lastOver = laterOf(latest.getLastOverTime(), observed);
            warningRecordMapper.touch(latest.getId(), record.getCrowdIndex(), lastOver);
            latest.setCrowdIndex(record.getCrowdIndex());
            latest.setLastOverTime(lastOver);
            return new Evaluation(toVO(latest), false);
        }

        boolean upgrade = RED.equals(desired);
        latest.setStatus(1);
        latest.setHandledTime(LocalDateTime.now());
        latest.setHandleReason(appendReason(latest.getHandleReason(),
                upgrade ? "系统自动升级为红色预警" : "系统自动降级为黄色预警"));
        latest.setCrowdIndex(record.getCrowdIndex());
        warningRecordMapper.updateLifecycle(latest);

        WarningRecord created = insert(record, areaCode, areaName, desired);
        systemNoticeMapper.relinkWarningId(latest.getId(), created.getId());
        return new Evaluation(toVO(created), true);
    }

    /**
     * 场景切换或阈值调整后，按当前场景/来源的最新客流重查。
     * 无记录的区域保持未知，不因“缺失”而自动关闭已有预警。
     */
    public void reevaluateScenario(ParkInfo park, List<CrowdData> latestRecords) {
        for (CrowdData record : latestRecords) {
            evaluateCrowd(record, record.getAreaCode(), record.getAreaName(), park);
        }
    }

    private WarningRecord insert(CrowdData record, String areaCode, String areaName, String level) {
        WarningRecord warning = new WarningRecord();
        warning.setAreaId(record.getAreaId());
        warning.setAreaCode(areaCode);
        warning.setAreaName(areaName);
        warning.setLevel(level);
        warning.setCrowdIndex(record.getCrowdIndex());
        warning.setStatus(0);
        warning.setTriggerTime(record.getRecordTime());
        warning.setLastOverTime(record.getRecordTime());
        warning.setScenarioId(record.getScenarioId());
        warning.setDataSource(record.getDataSource());
        warningRecordMapper.insert(warning);
        return warning;
    }

    /**
     * 默认黄色从 61 开始（含），红色大于 80（不含）。
     * levelIndex 按 D13 向上取整后的整数判定；阈值可调但颜色分级不受影响。
     */
    private String desiredLevel(int levelIndex, ParkInfo park) {
        if (levelIndex > park.getThresholdRed()) {
            return RED;
        }
        if (levelIndex >= park.getThresholdYellow()) {
            return YELLOW;
        }
        return null;
    }

    /**
     * 追加状态留痕，保留人工处理原因与自动迁移过程，超长截断到表字段上限 255。
     */
    public static String appendReason(String existing, String addition) {
        String base = existing == null ? "" : existing.trim();
        String text = base.isEmpty() ? addition : base + "；" + addition;
        return text.length() <= 255 ? text : text.substring(0, 255);
    }

    private LocalDateTime laterOf(LocalDateTime left, LocalDateTime right) {
        if (left == null) {
            return right;
        }
        return right != null && right.isAfter(left) ? right : left;
    }

    public WarningVO toVO(WarningRecord warning) {
        if (warning == null) {
            return null;
        }
        WarningVO vo = new WarningVO();
        vo.setId(Long.toString(warning.getId()));
        vo.setAreaId(Long.toString(warning.getAreaId()));
        vo.setAreaCode(warning.getAreaCode());
        vo.setAreaName(warning.getAreaName());
        vo.setLevel(warning.getLevel());
        vo.setCrowdIndex(warning.getCrowdIndex() == null ? null : warning.getCrowdIndex().doubleValue());
        vo.setStatus(warning.getStatus());
        vo.setTriggerTime(format(warning.getTriggerTime()));
        vo.setLastOverTime(format(warning.getLastOverTime()));
        vo.setHandledBy(warning.getHandledByName() != null
                ? warning.getHandledByName()
                : (warning.getHandledBy() == null ? null : Long.toString(warning.getHandledBy())));
        vo.setHandledTime(format(warning.getHandledTime()));
        vo.setHandleReason(warning.getHandleReason());
        vo.setNotice(warning.getNotice());
        vo.setResolvedTime(format(warning.getResolvedTime()));
        vo.setScenarioId(warning.getScenarioId());
        vo.setDataSource(warning.getDataSource());
        return vo;
    }

    private String format(LocalDateTime value) {
        return value == null ? null : value.format(TimeFormats.DATE_TIME);
    }
}
