package com.snowvalley.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 只修改预警阈值；服务端再校验 yellow &lt; red。
 * 热力颜色分级（30/60/80）为固定业务口径，不在此处调整。
 */
public class ThresholdUpdateRequest {

    @NotNull(message = "yellow 不能为空")
    @Min(value = 1, message = "yellow 必须大于等于 1")
    @Max(value = 99, message = "yellow 必须小于等于 99")
    private Integer yellow;

    @NotNull(message = "red 不能为空")
    @Min(value = 2, message = "red 必须大于等于 2")
    @Max(value = 100, message = "red 必须小于等于 100")
    private Integer red;

    public Integer getYellow() {
        return yellow;
    }

    public void setYellow(Integer yellow) {
        this.yellow = yellow;
    }

    public Integer getRed() {
        return red;
    }

    public void setRed(Integer red) {
        this.red = red;
    }
}
