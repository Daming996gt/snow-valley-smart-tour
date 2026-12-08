package com.snowvalley.vo;

/**
 * 反馈提交结果。不回传正文，避免未经处理的用户内容进入其他端输出。
 */
public class FeedbackResultVO {

    private String id;
    private Integer status;
    private String createdAt;

    public FeedbackResultVO() {
    }

    public FeedbackResultVO(String id, Integer status, String createdAt) {
        this.id = id;
        this.status = status;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
