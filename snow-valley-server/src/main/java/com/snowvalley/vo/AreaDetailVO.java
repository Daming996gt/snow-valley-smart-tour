package com.snowvalley.vo;

import java.util.ArrayList;
import java.util.List;

/**
 * 区域详情，包含该区域的项目列表。
 */
public class AreaDetailVO extends AreaVO {

    private List<AttractionVO> attractions = new ArrayList<>();

    public List<AttractionVO> getAttractions() {
        return attractions;
    }

    public void setAttractions(List<AttractionVO> attractions) {
        this.attractions = attractions;
    }
}
