package com.snowvalley.service;

import com.snowvalley.entity.OperationLog;
import com.snowvalley.mapper.OperationLogMapper;
import org.springframework.stereotype.Service;

/**
 * 管理写操作审计。调用方应在事务内使用，保证业务与审计同成同败。
 */
@Service
public class AuditLogService {

    private final OperationLogMapper operationLogMapper;

    public AuditLogService(OperationLogMapper operationLogMapper) {
        this.operationLogMapper = operationLogMapper;
    }

    public void recordSuccess(long adminId, String operation, String targetType, String targetId, String ip) {
        OperationLog entry = new OperationLog();
        entry.setAdminId(adminId);
        entry.setOperation(operation);
        entry.setTargetType(targetType);
        entry.setTargetId(targetId);
        entry.setResult("SUCCESS");
        entry.setIp(ip);
        operationLogMapper.insert(entry);
    }
}
