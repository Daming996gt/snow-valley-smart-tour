package com.snowvalley.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 意见反馈。长度在服务层按去除控制字符后的正文再次校验。
 */
public class FeedbackRequest {

    @NotBlank(message = "content 不能为空")
    @Size(max = 500, message = "content 不能超过 500 个字符")
    private String content;

    @Size(max = 64, message = "contact 不能超过 64 个字符")
    private String contact;

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }
}
