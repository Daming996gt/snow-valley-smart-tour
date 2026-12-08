package com.snowvalley.service;

import com.snowvalley.common.BusinessException;
import com.snowvalley.common.ResultCode;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 客流指数唯一计算口径（D13）：
 * I = min(100, N / K × 100)，保留两位小数；
 * 等级指数 = 0 保持 0，其余向上取整；等级按等级指数落入 0—30 / 31—60 / 61—80 / 81—100。
 * 前端、热力颜色、预警与测试必须复用同一规则，不得一端取整、一端直接比较。
 */
public final class CrowdIndexCalculator {

    public static final String SMOOTH = "SMOOTH";
    public static final String MODERATE = "MODERATE";
    public static final String CROWDED = "CROWDED";
    public static final String HIGHLY_CROWDED = "HIGHLY_CROWDED";

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private CrowdIndexCalculator() {
    }

    public record IndexResult(BigDecimal rawIndex, int levelIndex, String level) {
    }

    public static IndexResult calculate(int visitorCount, int capacity) {
        if (visitorCount < 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "visitorCount 不能为负数");
        }
        if (capacity <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "区域容量必须大于 0，无法计算客流指数");
        }
        BigDecimal raw = BigDecimal.valueOf((long) visitorCount * 100L)
                .divide(BigDecimal.valueOf(capacity), 2, RoundingMode.HALF_UP);
        if (raw.compareTo(HUNDRED) > 0) {
            raw = HUNDRED.setScale(2, RoundingMode.UNNECESSARY);
        }
        int levelIndex = levelIndex(raw);
        return new IndexResult(raw, levelIndex, level(levelIndex));
    }

    public static int levelIndex(BigDecimal rawIndex) {
        if (rawIndex == null) {
            return 0;
        }
        BigDecimal normalized = rawIndex.max(BigDecimal.ZERO).min(HUNDRED);
        if (normalized.compareTo(BigDecimal.ZERO) == 0) {
            return 0;
        }
        return normalized.setScale(0, RoundingMode.CEILING).intValue();
    }

    public static String level(int levelIndex) {
        if (levelIndex <= 30) {
            return SMOOTH;
        }
        if (levelIndex <= 60) {
            return MODERATE;
        }
        if (levelIndex <= 80) {
            return CROWDED;
        }
        return HIGHLY_CROWDED;
    }
}
