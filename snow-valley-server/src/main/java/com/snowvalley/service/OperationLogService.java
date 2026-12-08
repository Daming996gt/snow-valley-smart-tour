package com.snowvalley.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.snowvalley.common.PageResult;
import com.snowvalley.common.TimeFormats;
import com.snowvalley.common.TimeParams;
import com.snowvalley.dto.OperationLogQuery;
import com.snowvalley.entity.OperationLog;
import com.snowvalley.mapper.OperationLogMapper;
import com.snowvalley.vo.OperationLogVO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 操作日志只读查询（A11）。
 * 不提供新增、修改或删除入口；目标字段输出前过滤密码、令牌等敏感关键词。
 */
@Service
public class OperationLogService {

    private static final Pattern SENSITIVE = Pattern.compile(
            "(?i)(password|passwd|pwd|hash|secret|token|authorization|bearer)");

    private final OperationLogMapper operationLogMapper;

    public OperationLogService(OperationLogMapper operationLogMapper) {
        this.operationLogMapper = operationLogMapper;
    }

    public PageResult<OperationLogVO> list(OperationLogQuery query) {
        LocalDateTime start = TimeParams.parseRequired("startTime", query.getStartTime());
        LocalDateTime end = TimeParams.parseRequired("endTime", query.getEndTime());
        TimeParams.requireValidRange(start, end);

        Long adminId = query.getAdminId() == null || query.getAdminId().isBlank()
                ? null : Long.valueOf(query.getAdminId());
        Page<OperationLog> page = new Page<>(query.getPageNum(), query.getPageSize());

        IPage<OperationLog> result = operationLogMapper.selectPage(
                page, adminId, trimToNull(query.getOperation()), trimToNull(query.getTargetType()),
                start, end);
        List<OperationLogVO> list = new ArrayList<>();
        for (OperationLog log : result.getRecords()) {
            list.add(toVO(log));
        }
        return new PageResult<>(result.getTotal(), list, result.getCurrent(), result.getSize(),
                result.getPages());
    }

    private OperationLogVO toVO(OperationLog log) {
        OperationLogVO vo = new OperationLogVO();
        vo.setId(Long.toString(log.getId()));
        vo.setAdminId(log.getAdminId() == null ? null : Long.toString(log.getAdminId()));
        vo.setAdminUsername(sanitize(log.getAdminUsername(), 64));
        vo.setOperation(sanitize(log.getOperation(), 64));
        vo.setTargetType(sanitize(log.getTargetType(), 32));
        vo.setTargetId(sanitize(log.getTargetId(), 64));
        vo.setResult(log.getResult());
        vo.setIp(log.getIp());
        vo.setCreatedAt(log.getCreateTime() == null ? null
                : log.getCreateTime().format(TimeFormats.DATE_TIME));
        return vo;
    }

    private String sanitize(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String cleaned = value.replace('\r', '_').replace('\n', '_');
        if (cleaned.length() > maxLength) {
            cleaned = cleaned.substring(0, maxLength);
        }
        return SENSITIVE.matcher(cleaned).find() ? "***" : cleaned;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
