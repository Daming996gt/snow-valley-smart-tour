package com.snowvalley.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class NoticeUpsertRequest {

    @NotBlank(message = "title 不能为空")
    @Size(max = 128, message = "title 不能超过 128 字")
    private String title;

    @NotBlank(message = "content 不能为空")
    @Size(max = 2000, message = "content 不能超过 2000 字")
    private String content;

    @NotNull(message = "status 不能为空")
    @Min(value = 0, message = "status 只能是 0 或 1")
    @Max(value = 1, message = "status 只能是 0 或 1")
    private Integer status;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
