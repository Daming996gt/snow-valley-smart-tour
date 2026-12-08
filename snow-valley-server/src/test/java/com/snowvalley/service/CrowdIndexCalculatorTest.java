package com.snowvalley.service;

import com.snowvalley.common.BusinessException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 客流指数与等级边界。验证 D13 的“保留两位小数 + 向上取整后分级”，
 * 特别是小数分级边界 30.00/30.01、60.00/60.01、80.00/80.01。
 */
class CrowdIndexCalculatorTest {

    @Test
    void levelIndexUsesCeilingForDecimalIndices() {
        assertEquals(0, CrowdIndexCalculator.levelIndex(new BigDecimal("0.00")));
        assertEquals(1, CrowdIndexCalculator.levelIndex(new BigDecimal("0.01")));
        assertEquals(30, CrowdIndexCalculator.levelIndex(new BigDecimal("30.00")));
        assertEquals(31, CrowdIndexCalculator.levelIndex(new BigDecimal("30.01")));
        assertEquals(60, CrowdIndexCalculator.levelIndex(new BigDecimal("60.00")));
        assertEquals(61, CrowdIndexCalculator.levelIndex(new BigDecimal("60.01")));
        assertEquals(80, CrowdIndexCalculator.levelIndex(new BigDecimal("80.00")));
        assertEquals(81, CrowdIndexCalculator.levelIndex(new BigDecimal("80.01")));
        assertEquals(100, CrowdIndexCalculator.levelIndex(new BigDecimal("100.00")));
    }

    @Test
    void levelBoundariesFollow0To30And31To60And61To80And81To100() {
        assertEquals(CrowdIndexCalculator.SMOOTH, CrowdIndexCalculator.level(0));
        assertEquals(CrowdIndexCalculator.SMOOTH, CrowdIndexCalculator.level(30));
        assertEquals(CrowdIndexCalculator.MODERATE, CrowdIndexCalculator.level(31));
        assertEquals(CrowdIndexCalculator.MODERATE, CrowdIndexCalculator.level(60));
        assertEquals(CrowdIndexCalculator.CROWDED, CrowdIndexCalculator.level(61));
        assertEquals(CrowdIndexCalculator.CROWDED, CrowdIndexCalculator.level(80));
        assertEquals(CrowdIndexCalculator.HIGHLY_CROWDED, CrowdIndexCalculator.level(81));
        assertEquals(CrowdIndexCalculator.HIGHLY_CROWDED, CrowdIndexCalculator.level(100));
    }

    @Test
    void calculateRoundsToTwoDecimalsThenCeilsForLevel() {
        CrowdIndexCalculator.IndexResult thirds = CrowdIndexCalculator.calculate(1, 3);
        assertEquals(new BigDecimal("33.33"), thirds.rawIndex());
        assertEquals(34, thirds.levelIndex());
        assertEquals(CrowdIndexCalculator.MODERATE, thirds.level());

        CrowdIndexCalculator.IndexResult twoThirds = CrowdIndexCalculator.calculate(2, 3);
        assertEquals(new BigDecimal("66.67"), twoThirds.rawIndex());
        assertEquals(67, twoThirds.levelIndex());
        assertEquals(CrowdIndexCalculator.CROWDED, twoThirds.level());
    }

    @Test
    void calculateClampsIndexAtHundred() {
        CrowdIndexCalculator.IndexResult over = CrowdIndexCalculator.calculate(250, 200);
        assertEquals(new BigDecimal("100.00"), over.rawIndex());
        assertEquals(100, over.levelIndex());
        assertEquals(CrowdIndexCalculator.HIGHLY_CROWDED, over.level());
    }

    @Test
    void invalidCapacityAndNegativeVisitorsAreRejected() {
        BusinessException zeroCapacity = assertThrows(BusinessException.class,
                () -> CrowdIndexCalculator.calculate(10, 0));
        assertEquals(400, zeroCapacity.getResultCode().getCode());

        BusinessException negative = assertThrows(BusinessException.class,
                () -> CrowdIndexCalculator.calculate(-1, 100));
        assertEquals(400, negative.getResultCode().getCode());
    }
}
