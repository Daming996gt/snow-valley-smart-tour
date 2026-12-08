package com.snowvalley.algorithm.cost;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * 原文 6.5 推荐的第一版算法参数。四组权重之和均为 1。
 * 这些是项目初始设计值，不是真实用户实验结论。
 */
public enum RoutePreference {

    BALANCED("BALANCED", "0.4", "0.3", "0.3"),
    LESS_QUEUE("LESS_QUEUE", "0.6", "0.1", "0.3"),
    LESS_WALK("LESS_WALK", "0.2", "0.6", "0.2"),
    AVOID_CROWD("AVOID_CROWD", "0.2", "0.2", "0.6");

    private final String code;
    private final BigDecimal alpha;
    private final BigDecimal beta;
    private final BigDecimal gamma;

    RoutePreference(String code, String alpha, String beta, String gamma) {
        this.code = code;
        this.alpha = new BigDecimal(alpha);
        this.beta = new BigDecimal(beta);
        this.gamma = new BigDecimal(gamma);
    }

    public String code() {
        return code;
    }

    public BigDecimal alpha() {
        return alpha;
    }

    public BigDecimal beta() {
        return beta;
    }

    public BigDecimal gamma() {
        return gamma;
    }

    public static RoutePreference fromCode(String code) {
        Objects.requireNonNull(code, "偏好不能为空");
        for (RoutePreference preference : values()) {
            if (preference.code.equals(code)) {
                return preference;
            }
        }
        throw new IllegalArgumentException("未知路线偏好: " + code);
    }
}
