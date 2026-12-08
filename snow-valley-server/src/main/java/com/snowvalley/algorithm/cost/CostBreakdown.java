package com.snowvalley.algorithm.cost;

import java.math.BigDecimal;

/**
 * 成本结果同时保留原始分项与归一化分项：
 * totalWaitMinutes / totalWalkMinutes 为分钟；tNorm / dNorm / wNorm / totalCost 为 0—1 评分。
 */
public record CostBreakdown(String appliedPreference,
                            BigDecimal alpha,
                            BigDecimal beta,
                            BigDecimal gamma,
                            RawRouteCost raw,
                            Integer waitReferenceMinutes,
                            Integer walkReferenceMinutes,
                            BigDecimal tNorm,
                            BigDecimal dNorm,
                            BigDecimal wNorm,
                            BigDecimal totalCost) {
}
