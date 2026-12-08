package com.snowvalley.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 保存路线快照请求。算法数值必须与推荐凭据中的签名快照一致；
 * 后端重新校验凭据与完整快照后才落库，不接受前端任意 totalCost 或顺序。
 */
public class RouteSaveRequest {

    @NotBlank(message = "routeName 不能为空")
    @Size(max = 64, message = "routeName 不能超过 64 个字符")
    private String routeName;

    @NotBlank(message = "preference 不能为空")
    @Pattern(regexp = "^(BALANCED|LESS_QUEUE|LESS_WALK|AVOID_CROWD)$",
            message = "preference 只能是四种路线偏好之一")
    private String preference;

    @NotBlank(message = "startAreaId 不能为空")
    @Pattern(regexp = "^[0-9]+$", message = "startAreaId 必须为数字字符串")
    private String startAreaId;

    @NotNull(message = "maxDuration 不能为空")
    @Min(value = 30, message = "maxDuration 不能小于 30")
    @Max(value = 480, message = "maxDuration 不能超过 480")
    private Integer maxDuration;

    @NotBlank(message = "computedAt 不能为空")
    private String computedAt;

    @NotNull(message = "totalWaitMinutes 不能为空")
    @Min(value = 0, message = "totalWaitMinutes 不能为负数")
    private Integer totalWaitMinutes;

    @NotNull(message = "totalWalkMinutes 不能为空")
    @Min(value = 0, message = "totalWalkMinutes 不能为负数")
    private Integer totalWalkMinutes;

    @DecimalMin(value = "0", message = "crowdCost 不能小于 0")
    @DecimalMax(value = "1", message = "crowdCost 不能大于 1")
    private BigDecimal crowdCost;

    @NotNull(message = "totalCost 不能为空")
    @DecimalMin(value = "0", message = "totalCost 不能小于 0")
    @DecimalMax(value = "1", message = "totalCost 不能大于 1")
    private BigDecimal totalCost;

    @NotEmpty(message = "attractions 不能为空")
    @Valid
    private List<Stop> attractions = new ArrayList<>();

    /** 推荐接口返回的后端签名凭据（[工程补充]）。 */
    @NotBlank(message = "saveToken 不能为空")
    @Size(max = 8192, message = "saveToken 过长")
    private String saveToken;

    public String getRouteName() { return routeName; }
    public void setRouteName(String routeName) { this.routeName = routeName; }
    public String getPreference() { return preference; }
    public void setPreference(String preference) { this.preference = preference; }
    public String getStartAreaId() { return startAreaId; }
    public void setStartAreaId(String startAreaId) { this.startAreaId = startAreaId; }
    public Integer getMaxDuration() { return maxDuration; }
    public void setMaxDuration(Integer maxDuration) { this.maxDuration = maxDuration; }
    public String getComputedAt() { return computedAt; }
    public void setComputedAt(String computedAt) { this.computedAt = computedAt; }
    public Integer getTotalWaitMinutes() { return totalWaitMinutes; }
    public void setTotalWaitMinutes(Integer totalWaitMinutes) {
        this.totalWaitMinutes = totalWaitMinutes;
    }
    public Integer getTotalWalkMinutes() { return totalWalkMinutes; }
    public void setTotalWalkMinutes(Integer totalWalkMinutes) {
        this.totalWalkMinutes = totalWalkMinutes;
    }
    public BigDecimal getCrowdCost() { return crowdCost; }
    public void setCrowdCost(BigDecimal crowdCost) { this.crowdCost = crowdCost; }
    public BigDecimal getTotalCost() { return totalCost; }
    public void setTotalCost(BigDecimal totalCost) { this.totalCost = totalCost; }
    public List<Stop> getAttractions() { return attractions; }
    public void setAttractions(List<Stop> attractions) { this.attractions = attractions; }
    public String getSaveToken() { return saveToken; }
    public void setSaveToken(String saveToken) { this.saveToken = saveToken; }

    public static class Stop {

        @NotBlank(message = "attractionId 不能为空")
        @Pattern(regexp = "^[0-9]+$", message = "attractionId 必须为数字字符串")
        private String attractionId;

        @NotNull(message = "sequence 不能为空")
        @Min(value = 1, message = "sequence 必须从 1 开始")
        private Integer sequence;

        @Min(value = 0, message = "waitMinutes 不能为负数")
        private Integer waitMinutes;

        @Pattern(regexp = "^(SMOOTH|MODERATE|CROWDED|HIGHLY_CROWDED)$",
                message = "crowdLevel 不是合法拥挤等级")
        private String crowdLevel;

        public String getAttractionId() { return attractionId; }
        public void setAttractionId(String attractionId) { this.attractionId = attractionId; }
        public Integer getSequence() { return sequence; }
        public void setSequence(Integer sequence) { this.sequence = sequence; }
        public Integer getWaitMinutes() { return waitMinutes; }
        public void setWaitMinutes(Integer waitMinutes) { this.waitMinutes = waitMinutes; }
        public String getCrowdLevel() { return crowdLevel; }
        public void setCrowdLevel(String crowdLevel) { this.crowdLevel = crowdLevel; }
    }
}
