package com.snowvalley.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * 管理端区域列表查询，包含关闭区域。
 */
public class AdminAreaQuery extends PageQuery {

    @Size(max = 64, message = "keyword 长度不能超过 64")
    private String keyword;

    @Min(value = 0, message = "isOpen 只能是 0 或 1")
    @Max(value = 1, message = "isOpen 只能是 0 或 1")
    private Integer isOpen;

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public Integer getIsOpen() {
        return isOpen;
    }

    public void setIsOpen(Integer isOpen) {
        this.isOpen = isOpen;
    }
}
