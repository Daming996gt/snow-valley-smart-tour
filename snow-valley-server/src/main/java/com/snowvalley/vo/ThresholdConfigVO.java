package com.snowvalley.vo;

import java.util.ArrayList;
import java.util.List;

/**
 * 阈值配置：warning 可调，colorBands 为固定热力颜色口径（只读）。
 */
public class ThresholdConfigVO {

    private WarningThresholdVO warning = new WarningThresholdVO();
    private List<ColorBandVO> colorBands = new ArrayList<>();
    private String updatedAt;
    private String note;

    public WarningThresholdVO getWarning() {
        return warning;
    }

    public void setWarning(WarningThresholdVO warning) {
        this.warning = warning;
    }

    public List<ColorBandVO> getColorBands() {
        return colorBands;
    }

    public void setColorBands(List<ColorBandVO> colorBands) {
        this.colorBands = colorBands;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public static class WarningThresholdVO {
        private Integer yellow;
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

    public static class ColorBandVO {
        private String level;
        private Integer minIndex;
        private Integer maxIndex;
        private String color;

        public ColorBandVO() {
        }

        public ColorBandVO(String level, Integer minIndex, Integer maxIndex, String color) {
            this.level = level;
            this.minIndex = minIndex;
            this.maxIndex = maxIndex;
            this.color = color;
        }

        public String getLevel() {
            return level;
        }

        public void setLevel(String level) {
            this.level = level;
        }

        public Integer getMinIndex() {
            return minIndex;
        }

        public void setMinIndex(Integer minIndex) {
            this.minIndex = minIndex;
        }

        public Integer getMaxIndex() {
            return maxIndex;
        }

        public void setMaxIndex(Integer maxIndex) {
            this.maxIndex = maxIndex;
        }

        public String getColor() {
            return color;
        }

        public void setColor(String color) {
            this.color = color;
        }
    }
}
