package com.snowvalley.vo;

/**
 * 管理端项目视图，包含停用项目与静态介绍。
 */
public class AdminAttractionVO extends AttractionVO {

    private String description;
    private String createTime;
    private String updateTime;

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(String updateTime) {
        this.updateTime = updateTime;
    }
}
