package com.snowvalley.vo;

import java.util.ArrayList;
import java.util.List;

/**
 * 地图配置。坐标与画布均为原创示意图，不是真实测绘。
 */
public class MapConfigVO {

    private String version;
    private String backgroundUrl;
    private Integer width;
    private Integer height;
    private boolean isAssumption;
    private String updatedAt;
    private List<MapAreaVO> areas = new ArrayList<>();
    private List<MapAttractionVO> attractions = new ArrayList<>();

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getBackgroundUrl() {
        return backgroundUrl;
    }

    public void setBackgroundUrl(String backgroundUrl) {
        this.backgroundUrl = backgroundUrl;
    }

    public Integer getWidth() {
        return width;
    }

    public void setWidth(Integer width) {
        this.width = width;
    }

    public Integer getHeight() {
        return height;
    }

    public void setHeight(Integer height) {
        this.height = height;
    }

    public boolean getIsAssumption() {
        return isAssumption;
    }

    public void setIsAssumption(boolean isAssumption) {
        this.isAssumption = isAssumption;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<MapAreaVO> getAreas() {
        return areas;
    }

    public void setAreas(List<MapAreaVO> areas) {
        this.areas = areas;
    }

    public List<MapAttractionVO> getAttractions() {
        return attractions;
    }

    public void setAttractions(List<MapAttractionVO> attractions) {
        this.attractions = attractions;
    }

    public static class MapAreaVO {

        private String areaId;
        private String areaCode;
        private Double x;
        private Double y;
        private Double width;
        private Double height;

        public String getAreaId() {
            return areaId;
        }

        public void setAreaId(String areaId) {
            this.areaId = areaId;
        }

        public String getAreaCode() {
            return areaCode;
        }

        public void setAreaCode(String areaCode) {
            this.areaCode = areaCode;
        }

        public Double getX() {
            return x;
        }

        public void setX(Double x) {
            this.x = x;
        }

        public Double getY() {
            return y;
        }

        public void setY(Double y) {
            this.y = y;
        }

        public Double getWidth() {
            return width;
        }

        public void setWidth(Double width) {
            this.width = width;
        }

        public Double getHeight() {
            return height;
        }

        public void setHeight(Double height) {
            this.height = height;
        }
    }

    public static class MapAttractionVO {

        private String attractionId;
        private Double x;
        private Double y;
        private String markerIcon;

        public String getAttractionId() {
            return attractionId;
        }

        public void setAttractionId(String attractionId) {
            this.attractionId = attractionId;
        }

        public Double getX() {
            return x;
        }

        public void setX(Double x) {
            this.x = x;
        }

        public Double getY() {
            return y;
        }

        public void setY(Double y) {
            this.y = y;
        }

        public String getMarkerIcon() {
            return markerIcon;
        }

        public void setMarkerIcon(String markerIcon) {
            this.markerIcon = markerIcon;
        }
    }
}
