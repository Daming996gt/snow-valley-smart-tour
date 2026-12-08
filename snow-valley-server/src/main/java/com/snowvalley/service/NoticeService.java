package com.snowvalley.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.snowvalley.common.BusinessException;
import com.snowvalley.common.PageResult;
import com.snowvalley.common.ResultCode;
import com.snowvalley.common.TimeFormats;
import com.snowvalley.dto.AdminNoticeQuery;
import com.snowvalley.dto.NoticeUpsertRequest;
import com.snowvalley.entity.ParkInfo;
import com.snowvalley.entity.SysAdmin;
import com.snowvalley.entity.SystemNotice;
import com.snowvalley.mapper.SysAdminMapper;
import com.snowvalley.mapper.SystemNoticeMapper;
import com.snowvalley.vo.NoticeVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 公告管理与游客首页公告查询。
 * 游客只读取已发布公告；与预警关联的自动引导公告在预警恢复/关闭后不再展示。
 */
@Service
public class NoticeService {

    private final SystemNoticeMapper systemNoticeMapper;
    private final CurrentDataService currentDataService;
    private final SysAdminMapper sysAdminMapper;
    private final AuditLogService auditLogService;

    public NoticeService(SystemNoticeMapper systemNoticeMapper,
                         CurrentDataService currentDataService,
                         SysAdminMapper sysAdminMapper,
                         AuditLogService auditLogService) {
        this.systemNoticeMapper = systemNoticeMapper;
        this.currentDataService = currentDataService;
        this.sysAdminMapper = sysAdminMapper;
        this.auditLogService = auditLogService;
    }

    public PageResult<NoticeVO> adminList(AdminNoticeQuery query) {
        Page<SystemNotice> page = query.toPage(Set.of());
        IPage<SystemNotice> result = systemNoticeMapper.selectPage(page, query.getStatus());
        List<NoticeVO> list = new ArrayList<>();
        for (SystemNotice notice : result.getRecords()) {
            list.add(toVO(notice));
        }
        return new PageResult<>(result.getTotal(), list, result.getCurrent(), result.getSize(),
                result.getPages());
    }

    @Transactional
    public NoticeVO create(NoticeUpsertRequest request, long adminId, String ip) {
        SystemNotice notice = new SystemNotice();
        notice.setTitle(request.getTitle().trim());
        notice.setContent(request.getContent().trim());
        notice.setStatus(request.getStatus());
        notice.setPublishTime(Integer.valueOf(1).equals(request.getStatus()) ? LocalDateTime.now() : null);
        notice.setCreatedBy(username(adminId));
        systemNoticeMapper.insert(notice);
        auditLogService.recordSuccess(adminId, "NOTICE_CREATE", "system_notice",
                Long.toString(notice.getId()), ip);
        return toVO(notice);
    }

    @Transactional
    public NoticeVO update(long id, NoticeUpsertRequest request, long adminId, String ip) {
        SystemNotice notice = systemNoticeMapper.findById(id);
        if (notice == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "公告不存在");
        }
        notice.setTitle(request.getTitle().trim());
        notice.setContent(request.getContent().trim());
        notice.setStatus(request.getStatus());
        if (Integer.valueOf(1).equals(request.getStatus())) {
            if (notice.getPublishTime() == null) {
                notice.setPublishTime(LocalDateTime.now());
            }
        } else {
            notice.setPublishTime(null);
        }
        systemNoticeMapper.update(notice);
        auditLogService.recordSuccess(adminId, "NOTICE_UPDATE", "system_notice",
                Long.toString(notice.getId()), ip);
        return toVO(notice);
    }

    @Transactional
    public void delete(long id, long adminId, String ip) {
        SystemNotice notice = systemNoticeMapper.findById(id);
        if (notice == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "公告不存在");
        }
        systemNoticeMapper.logicDelete(id);
        auditLogService.recordSuccess(adminId, "NOTICE_DELETE", "system_notice",
                Long.toString(id), ip);
    }

    public List<NoticeVO> publishedForHome(int limit) {
        if (limit < 1 || limit > 20) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "limit 必须在 1—20 之间");
        }
        ParkInfo park = currentDataService.requirePark();
        List<SystemNotice> notices = systemNoticeMapper.selectPublishedForScenario(
                park.getCurrentScenarioId(), park.getCurrentDataSource(), limit);
        List<NoticeVO> result = new ArrayList<>();
        for (SystemNotice notice : notices) {
            result.add(toVO(notice));
        }
        return result;
    }

    private String username(long adminId) {
        SysAdmin admin = sysAdminMapper.findById(adminId);
        return admin == null ? "admin:" + adminId : admin.getUsername();
    }

    private NoticeVO toVO(SystemNotice notice) {
        NoticeVO vo = new NoticeVO();
        vo.setId(Long.toString(notice.getId()));
        vo.setTitle(notice.getTitle());
        vo.setContent(notice.getContent());
        vo.setStatus(notice.getStatus());
        vo.setPublishTime(notice.getPublishTime() == null
                ? null : notice.getPublishTime().format(TimeFormats.DATE_TIME));
        vo.setCreatedBy(notice.getCreatedBy());
        return vo;
    }
}
