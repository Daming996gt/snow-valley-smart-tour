package com.snowvalley.vo;

/**
 * 收藏列表项。waitMinutes / crowdLevel 取自当前场景与当前来源，
 * 收藏记录本身只保存关联关系。缺失时保持 null / UNKNOWN。
 */
public class FavoriteItemVO {

    private String id;
    private String attractionId;
    private String attractionName;
    private String imageUrl;
    private String areaName;
    private Integer waitMinutes;
    private String crowdLevel;
    private Integer crowdLevelIndex;
    private String createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getAttractionId() { return attractionId; }
    public void setAttractionId(String attractionId) { this.attractionId = attractionId; }
    public String getAttractionName() { return attractionName; }
    public void setAttractionName(String attractionName) { this.attractionName = attractionName; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getAreaName() { return areaName; }
    public void setAreaName(String areaName) { this.areaName = areaName; }
    public Integer getWaitMinutes() { return waitMinutes; }
    public void setWaitMinutes(Integer waitMinutes) { this.waitMinutes = waitMinutes; }
    public String getCrowdLevel() { return crowdLevel; }
    public void setCrowdLevel(String crowdLevel) { this.crowdLevel = crowdLevel; }
    public Integer getCrowdLevelIndex() { return crowdLevelIndex; }
    public void setCrowdLevelIndex(Integer crowdLevelIndex) {
        this.crowdLevelIndex = crowdLevelIndex;
    }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
