package com.snowvalley.entity;

import java.time.LocalDateTime;

/**
 * 游客收藏。唯一键 (user_id, attraction_id) 覆盖逻辑删除行，
 * 取消后再次添加通过恢复原记录实现幂等。
 * attractionName / imageUrl / areaName 为联表只读字段。
 */
public class UserFavorite {

    private Long id;
    private Long userId;
    private Long attractionId;
    private Integer isDemo;
    private Integer deleted;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    private String attractionName;
    private String imageUrl;
    private String areaName;
    private Long areaId;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getAttractionId() { return attractionId; }
    public void setAttractionId(Long attractionId) { this.attractionId = attractionId; }
    public Integer getIsDemo() { return isDemo; }
    public void setIsDemo(Integer isDemo) { this.isDemo = isDemo; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
    public String getAttractionName() { return attractionName; }
    public void setAttractionName(String attractionName) { this.attractionName = attractionName; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getAreaName() { return areaName; }
    public void setAreaName(String areaName) { this.areaName = areaName; }
    public Long getAreaId() { return areaId; }
    public void setAreaId(Long areaId) { this.areaId = areaId; }
}
