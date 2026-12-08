package com.snowvalley.dto;

import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.snowvalley.common.BusinessException;
import com.snowvalley.common.ResultCode;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

import java.util.Set;

/**
 * 分页查询基类。pageSize 上限 100；排序字段必须通过服务端白名单。
 */
public class PageQuery {

    @Min(value = 1, message = "pageNum 必须大于等于 1")
    private long pageNum = 1;

    @Min(value = 1, message = "pageSize 必须大于等于 1")
    @Max(value = 100, message = "pageSize 不能超过 100")
    private long pageSize = 10;

    @Pattern(regexp = "^[a-z_]{0,32}$", message = "sortBy 只允许小写字母和下划线")
    private String sortBy;

    @Pattern(regexp = "(?i)^(asc|desc)$", message = "order 只能是 asc 或 desc")
    private String order = "asc";

    public <T> Page<T> toPage(Set<String> allowedSortColumns) {
        Page<T> page = new Page<>(pageNum, pageSize);

        if (sortBy == null || sortBy.isBlank()) {
            return page;
        }

        if (allowedSortColumns == null || !allowedSortColumns.contains(sortBy)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "sortBy 不在允许的排序字段内");
        }

        page.addOrder("desc".equalsIgnoreCase(order) ? OrderItem.desc(sortBy) : OrderItem.asc(sortBy));
        return page;
    }

    public long getPageNum() {
        return pageNum;
    }

    public void setPageNum(long pageNum) {
        this.pageNum = pageNum;
    }

    public long getPageSize() {
        return pageSize;
    }

    public void setPageSize(long pageSize) {
        this.pageSize = pageSize;
    }

    public String getSortBy() {
        return sortBy;
    }

    public void setSortBy(String sortBy) {
        this.sortBy = sortBy;
    }

    public String getOrder() {
        return order;
    }

    public void setOrder(String order) {
        this.order = order;
    }
}
