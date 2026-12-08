package com.snowvalley.controller;

import com.snowvalley.common.PageResult;
import com.snowvalley.common.Result;
import com.snowvalley.dto.OperationLogQuery;
import com.snowvalley.service.OperationLogService;
import com.snowvalley.vo.OperationLogVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 操作日志（A11），要求 ADMIN 角色。只读、分页、无删除入口。
 */
@RestController
@RequestMapping("/api/v1/admin/operation-logs")
public class AdminOperationLogController {

    private final OperationLogService operationLogService;

    public AdminOperationLogController(OperationLogService operationLogService) {
        this.operationLogService = operationLogService;
    }

    @GetMapping
    public Result<PageResult<OperationLogVO>> list(@Valid OperationLogQuery query) {
        return Result.success(operationLogService.list(query));
    }
}
