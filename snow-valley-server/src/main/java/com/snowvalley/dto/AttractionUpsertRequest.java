package com.snowvalley.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 项目新增/修改请求。动态等待时间不在此维护。
 */
public class AttractionUpsertRequest {

    @NotBlank(message = "areaId 不能为空")
    @Pattern(regexp = "^[0-9]+$", message = "areaId 必须为数字字符串")
    private String areaId;

    @NotBlank(message = "name 不能为空")
    @Size(max = 64, message = "name 长度不能超过 64")
    private String name;

    @Size(max = 32, message = "category 长度不能超过 32")
    private String category;

    @Size(max = 255, message = "imageUrl 长度不能超过 255")
    private String imageUrl;

    @Size(max = 2000, message = "description 长度不能超过 2000")
    private String description;

    @DecimalMin(value = "0.0", message = "posX 不能为负数")
    private Double posX;

    @DecimalMin(value = "0.0", message = "posY 不能为负数")
    private Double posY;

    @NotNull(message = "status 不能为空")
    @Min(value = 0, message = "status 只能是 0 或 1")
    @Max(value = 1, message = "status 只能是 0 或 1")
    private Integer status;

    @NotNull(message = "sortWeight 不能为空")
    @Min(value = 0, message = "sortWeight 不能为负数")
    @Max(value = 1000, message = "sortWeight 不能超过 1000")
    private Integer sortWeight;

    public String getAreaId() {
        return areaId;
    }

    public void setAreaId(String areaId) {
        this.areaId = areaId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Double getPosX() {
        return posX;
    }

    public void setPosX(Double posX) {
        this.posX = posX;
    }

    public Double getPosY() {
        return posY;
    }

    public void setPosY(Double posY) {
        this.posY = posY;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getSortWeight() {
        return sortWeight;
    }

    public void setSortWeight(Integer sortWeight) {
        this.sortWeight = sortWeight;
    }
}
