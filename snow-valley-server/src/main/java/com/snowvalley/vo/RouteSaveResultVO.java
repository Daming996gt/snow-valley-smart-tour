package com.snowvalley.vo;

/**
 * 保存路线结果。existed=true 表示同一用户的相同推荐凭据已保存过。
 */
public class RouteSaveResultVO {

    private String id;
    private String savedAt;
    private Boolean existed;

    public RouteSaveResultVO() {
    }

    public RouteSaveResultVO(String id, String savedAt, Boolean existed) {
        this.id = id;
        this.savedAt = savedAt;
        this.existed = existed;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSavedAt() { return savedAt; }
    public void setSavedAt(String savedAt) { this.savedAt = savedAt; }
    public Boolean getExisted() { return existed; }
    public void setExisted(Boolean existed) { this.existed = existed; }
}
