package com.snowvalley.vo;

/**
 * 管理端区域视图，在公开字段上增加创建/更新时间。
 */
public class AdminAreaVO extends AreaVO {

    private String createTime;
    private String updateTime;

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
