package com.snowvalley.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 管理员新增/修改请求。密码只在新增时必填；修改时留空表示保持原密码。
 * 密码仅以 BCrypt 哈希保存，任何响应都不返回哈希。
 */
public class AdminUpsertRequest {

    @NotBlank(message = "username 不能为空")
    @Size(min = 3, max = 64, message = "username 长度必须为 3—64 个字符")
    @Pattern(regexp = "^[A-Za-z0-9_.-]+$",
            message = "username 只允许字母、数字、下划线、点与中划线")
    private String username;

    private String password;

    @NotBlank(message = "role 不能为空")
    @Pattern(regexp = "^(ADMIN|ADMIN_MANAGE)$", message = "role 只能是 ADMIN 或 ADMIN_MANAGE")
    private String role;

    @NotNull(message = "status 不能为空")
    @Min(value = 0, message = "status 只能是 0 或 1")
    @Max(value = 1, message = "status 只能是 0 或 1")
    private Integer status;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
