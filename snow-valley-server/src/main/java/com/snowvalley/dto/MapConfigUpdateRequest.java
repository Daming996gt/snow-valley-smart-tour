package com.snowvalley.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 地图配置更新请求。坐标均为原创示意图坐标，不是真实测绘。
 * backgroundUrl 只接受部署包内受控资源路径，不接受任意文件路径或外部 URL。
 */
public class MapConfigUpdateRequest {

    @NotBlank(message = "version 不能为空")
    @Size(max = 32, message = "version 长度不能超过 32")
    private String version;

    @NotNull(message = "backgroundUrl 不能为空，可为空字符串")
    @Size(max = 255, message = "backgroundUrl 长度不能超过 255")
    private String backgroundUrl;

    @NotNull(message = "width 不能为空")
    @Min(value = 1, message = "width 必须大于 0")
    @Max(value = 5000, message = "width 不能超过 5000")
    private Integer width;

    @NotNull(message = "height 不能为空")
    @Min(value = 1, message = "height 必须大于 0")
    @Max(value = 5000, message = "height 不能超过 5000")
    private Integer height;

    @NotNull(message = "areas 不能为空")
    private List<@Valid AreaItem> areas;

    @NotNull(message = "attractions 不能为空")
    private List<@Valid AttractionItem> attractions;

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }
    public String getBackgroundUrl() { return backgroundUrl; }
    public void setBackgroundUrl(String backgroundUrl) { this.backgroundUrl = backgroundUrl; }
    public Integer getWidth() { return width; }
    public void setWidth(Integer width) { this.width = width; }
    public Integer getHeight() { return height; }
    public void setHeight(Integer height) { this.height = height; }
    public List<AreaItem> getAreas() { return areas; }
    public void setAreas(List<AreaItem> areas) { this.areas = areas; }
    public List<AttractionItem> getAttractions() { return attractions; }
    public void setAttractions(List<AttractionItem> attractions) { this.attractions = attractions; }

    public static class AreaItem {

        @NotBlank(message = "areaId 不能为空")
        @Pattern(regexp = "^[0-9]+$", message = "areaId 必须为数字字符串")
        private String areaId;

        @NotNull(message = "area.x 不能为空")
        private Double x;

        @NotNull(message = "area.y 不能为空")
        private Double y;

        private Double width;

        private Double height;

        public String getAreaId() { return areaId; }
        public void setAreaId(String areaId) { this.areaId = areaId; }
        public Double getX() { return x; }
        public void setX(Double x) { this.x = x; }
        public Double getY() { return y; }
        public void setY(Double y) { this.y = y; }
        public Double getWidth() { return width; }
        public void setWidth(Double width) { this.width = width; }
        public Double getHeight() { return height; }
        public void setHeight(Double height) { this.height = height; }
    }

    public static class AttractionItem {

        @NotBlank(message = "attractionId 不能为空")
        @Pattern(regexp = "^[0-9]+$", message = "attractionId 必须为数字字符串")
        private String attractionId;

        @NotNull(message = "attraction.x 不能为空")
        private Double x;

        @NotNull(message = "attraction.y 不能为空")
        private Double y;

        public String getAttractionId() { return attractionId; }
        public void setAttractionId(String attractionId) { this.attractionId = attractionId; }
        public Double getX() { return x; }
        public void setX(Double x) { this.x = x; }
        public Double getY() { return y; }
        public void setY(Double y) { this.y = y; }
    }
}
