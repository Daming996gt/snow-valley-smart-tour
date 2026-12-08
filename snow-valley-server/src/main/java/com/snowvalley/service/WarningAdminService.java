package com.snowvalley.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.snowvalley.common.BusinessException;
import com.snowvalley.common.PageResult;
import com.snowvalley.common.ResultCode;
import com.snowvalley.common.TimeParams;
import com.snowvalley.dto.AdminWarningQuery;
import com.snowvalley.dto.WarningHandleRequest;
import com.snowvalley.entity.SysAdmin;
import com.snowvalley.entity.SystemNotice;
import com.snowvalley.entity.WarningRecord;
import com.snowvalley.mapper.SysAdminMapper;
import com.snowvalley.mapper.SystemNoticeMapper;
import com.snowvalley.mapper.WarningRecordMapper;
import com.snowvalley.vo.WarningVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 管理端预警列表与人工处理。全部写操作与审计在同一事务内。
 * 已被升降级替换的旧预警拒绝再次处理，避免旧场景/旧过程的操作串到当前预警。
 */
@Service
public class WarningAdminService {

    private static final String ACTION_HANDLE = "HANDLE";
    private static final String ACTION_CLOSE = "CLOSE";

    private final WarningRecordMapper warningRecordMapper;
    private final SystemNoticeMapper systemNoticeMapper;
    private final SysAdminMapper sysAdminMapper;
    private final WarningService warningService;
    private final AuditLogService auditLogService;

    public WarningAdminService(WarningRecordMapper warningRecordMapper,
                               SystemNoticeMapper systemNoticeMapper,
                               SysAdminMapper sysAdminMapper,
                               WarningService warningService,
                               AuditLogService auditLogService) {
        this.warningRecordMapper = warningRecordMapper;
        this.systemNoticeMapper = systemNoticeMapper;
        this.sysAdminMapper = sysAdminMapper;
        this.warningService = warningService;
        this.auditLogService = auditLogService;
    }

    public PageResult<WarningVO> list(AdminWarningQuery query) {
        LocalDateTime start = TimeParams.parseOptional("startTime", query.getStartTime());
        LocalDateTime end = TimeParams.parseOptional("endTime", query.getEndTime());
        if ((start == null) != (end == null)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "startTime 与 endTime 必须同时提供");
        }
        if (start != null) {
            TimeParams.requireValidRange(start, end);
        }

        Long areaId = query.getAreaId() == null ? null : Long.valueOf(query.getAreaId());
        Page<WarningRecord> page = query.toPage(Set.of());
        IPage<WarningRecord> result = warningRecordMapper.selectPage(
                page, areaId, query.getLevel(), query.getStatus(), query.getScenarioId(), start, end);

        List<WarningVO> list = new ArrayList<>();
        for (WarningRecord record : result.getRecords()) {
            list.add(warningService.toVO(record));
        }
        return new PageResult<>(result.getTotal(), list, result.getCurrent(), result.getSize(),
                result.getPages());
    }

    @Transactional
    public WarningVO handle(long id, WarningHandleRequest request, long adminId, String ip) {
        WarningRecord warning = warningRecordMapper.findById(id);
        if (warning == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "预警不存在");
        }
        if (warning.getResolvedTime() != null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "预警已恢复，不能重复处理");
        }
        if (warningRecordMapper.countNewer(warning.getAreaId(), warning.getScenarioId(),
                warning.getDataSource(), warning.getId()) > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该预警已被升级/降级替换，请处理最新预警");
        }

        String action = request.getAction();
        String reason = request.getHandleReason();
        LocalDateTime now = LocalDateTime.now();
        boolean handle = ACTION_HANDLE.equals(action);
        if (!handle && !ACTION_CLOSE.equals(action)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "action 只能是 HANDLE 或 CLOSE");
        }

        warning.setStatus(1);
        warning.setHandledBy(adminId);
        warning.setHandledTime(now);
        if (handle) {
            // 人工确认：保持 resolved_time 为空，后续同级超限只刷新 last_over_time，不立即重建。
            warning.setHandleReason(warning.getHandleReason() == null || warning.getHandleReason().isBlank()
                    ? reason
                    : WarningService.appendReason(warning.getHandleReason(), reason));
        } else {
            if (Boolean.TRUE.equals(request.getPublishNotice())) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "关闭预警时不能继续发布自动引导公告");
            }
            warning.setResolvedTime(now);
            warning.setHandleReason(warning.getHandleReason() == null || warning.getHandleReason().isBlank()
                    ? reason
                    : WarningService.appendReason(warning.getHandleReason(), reason));
        }

        if (Boolean.TRUE.equals(request.getPublishNotice())) {
            publishNotice(warning, request, adminId, now, ip);
        }

        warningRecordMapper.updateLifecycle(warning);
        auditLogService.recordSuccess(adminId, handle ? "WARNING_HANDLE" : "WARNING_CLOSE",
                "warning_record", Long.toString(warning.getId()), ip);

        if (!handle) {
            systemNoticeMapper.unpublishByWarningId(warning.getId());
        }
        return warningService.toVO(warningRecordMapper.findById(warning.getId()));
    }

    private void publishNotice(WarningRecord warning, WarningHandleRequest request,
                               long adminId, LocalDateTime now, String ip) {
        String title = request.getNoticeTitle();
        String content = request.getNoticeContent();
        if (title == null || title.isBlank() || content == null || content.isBlank()) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "publishNotice=true 时 noticeTitle 与 noticeContent 不能为空");
        }

        SysAdmin admin = sysAdminMapper.findById(adminId);
        String username = admin == null ? "admin:" + adminId : admin.getUsername();

        SystemNotice notice = new SystemNotice();
        notice.setTitle(title.trim());
        notice.setContent(content.trim());
        notice.setStatus(1);
        notice.setPublishTime(now);
        notice.setCreatedBy(username);
        notice.setWarningId(warning.getId());
        systemNoticeMapper.insert(notice);

        warning.setNotice(content.trim().length() <= 500
                ? content.trim() : content.trim().substring(0, 500));
        auditLogService.recordSuccess(adminId, "NOTICE_PUBLISH", "system_notice",
                Long.toString(notice.getId()), ip);
    }
}
