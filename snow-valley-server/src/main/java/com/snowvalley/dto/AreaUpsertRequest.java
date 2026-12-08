package com.snowvalley.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 区域新增/修改请求，坐标边界由服务层按地图画布校验。
 */
public class AreaUpsertRequest {

    @NotBlank(message = "areaCode 不能为空")
    @Pattern(regexp = "^R[0-9]{2}$", message = "areaCode 必须形如 R01")
    private String areaCode;

    @NotBlank(message = "areaName 不能为空")
    @Size(max = 64, message = "areaName 长度不能超过 64")
    private String areaName;

    @DecimalMin(value = "0.0", message = "centerX 不能为负数")
    private Double centerX;

    @DecimalMin(value = "0.0", message = "centerY 不能为负数")
    private Double centerY;

    @NotNull(message = "capacity 不能为空")
    @Min(value = 1, message = "capacity 必须大于 0")
    @Max(value = 100000, message = "capacity 不能超过 100000")
    private Integer capacity;

    @NotNull(message = "isOpen 不能为空")
    @Min(value = 0, message = "isOpen 只能是 0 或 1")
    @Max(value = 1, message = "isOpen 只能是 0 或 1")
    private Integer isOpen;

    @Size(max = 255, message = "description 长度不能超过 255")
    private String description;

    public String getAreaCode() {
        return areaCode;
    }

    public void setAreaCode(String areaCode) {
        this.areaCode = areaCode;
    }

    public String getAreaName() {
        return areaName;
    }

    public void setAreaName(String areaName) {
        this.areaName = areaName;
    }

    public Double getCenterX() {
        return centerX;
    }

    public void setCenterX(Double centerX) {
        this.centerX = centerX;
    }

    public Double getCenterY() {
        return centerY;
    }

    public void setCenterY(Double centerY) {
        this.centerY = centerY;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public Integer getIsOpen() {
        return isOpen;
    }

    public void setIsOpen(Integer isOpen) {
        this.isOpen = isOpen;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
