package com.snowvalley.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 处理或关闭预警。HANDLE 表示人工确认（仍超限时继续留痕、不立即重建）；
 * CLOSE 表示人工结束本次超限过程（写入 resolved_time 并停止自动引导公告）。
 */
public class WarningHandleRequest {

    @NotBlank(message = "action 不能为空")
    @Pattern(regexp = "^(HANDLE|CLOSE)$", message = "action 只能是 HANDLE 或 CLOSE")
    private String action;

    @NotBlank(message = "handleReason 不能为空")
    @Size(min = 2, max = 255, message = "handleReason 长度必须为 2—255")
    private String handleReason;

    private Boolean publishNotice = Boolean.FALSE;

    @Size(max = 128, message = "noticeTitle 不能超过 128 字")
    private String noticeTitle;

    @Size(max = 1000, message = "noticeContent 不能超过 1000 字")
    private String noticeContent;

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getHandleReason() {
        return handleReason;
    }

    public void setHandleReason(String handleReason) {
        this.handleReason = handleReason;
    }

    public Boolean getPublishNotice() {
        return publishNotice;
    }

    public void setPublishNotice(Boolean publishNotice) {
        this.publishNotice = publishNotice;
    }

    public String getNoticeTitle() {
        return noticeTitle;
    }

    public void setNoticeTitle(String noticeTitle) {
        this.noticeTitle = noticeTitle;
    }

    public String getNoticeContent() {
        return noticeContent;
    }

    public void setNoticeContent(String noticeContent) {
        this.noticeContent = noticeContent;
    }
}
