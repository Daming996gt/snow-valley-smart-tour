package com.snowvalley.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 操作日志查询。只读接口，时间范围必填；不支持删除或修改。
 */
public class OperationLogQuery extends PageQuery {

    @Pattern(regexp = "^$|^[0-9]+$", message = "adminId 必须为数字字符串")
    private String adminId;

    @Size(max = 64, message = "operation 长度不能超过 64")
    private String operation;

    @Size(max = 32, message = "targetType 长度不能超过 32")
    private String targetType;

    @NotBlank(message = "startTime 不能为空")
    private String startTime;

    @NotBlank(message = "endTime 不能为空")
    private String endTime;

    public String getAdminId() { return adminId; }
    public void setAdminId(String adminId) { this.adminId = adminId; }
    public String getOperation() { return operation; }
    public void setOperation(String operation) { this.operation = operation; }
    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
}
