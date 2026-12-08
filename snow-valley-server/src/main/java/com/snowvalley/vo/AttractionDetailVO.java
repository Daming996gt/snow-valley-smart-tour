package com.snowvalley.vo;

/**
 * 项目详情，增加静态介绍与演示边界说明。
 */
public class AttractionDetailVO extends AttractionVO {

    private String description;
    private String note;

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
