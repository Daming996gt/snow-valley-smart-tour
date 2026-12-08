package com.snowvalley.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.snowvalley.common.BusinessException;
import com.snowvalley.common.PageResult;
import com.snowvalley.common.ResultCode;
import com.snowvalley.common.TimeFormats;
import com.snowvalley.dto.AdminUpsertRequest;
import com.snowvalley.entity.SysAdmin;
import com.snowvalley.mapper.SysAdminMapper;
import com.snowvalley.vo.AdminAccountVO;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 管理员账号维护（A10）。
 *
 * <p>密码只保存 BCrypt 哈希，响应不含哈希；任何修改都会推进 {@code update_time}，
 * 身份拦截器据此使该账号此前签发的令牌立即失效，与停用/角色变更采用同一策略。</p>
 */
@Service
public class AdminAccountService {

    private static final int PASSWORD_MIN_LENGTH = 6;
    private static final int PASSWORD_MAX_LENGTH = 64;
    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_ADMIN_MANAGE = "ADMIN_MANAGE";

    private final SysAdminMapper sysAdminMapper;
    private final AuditLogService auditLogService;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AdminAccountService(SysAdminMapper sysAdminMapper, AuditLogService auditLogService) {
        this.sysAdminMapper = sysAdminMapper;
        this.auditLogService = auditLogService;
    }

    public PageResult<AdminAccountVO> list(long pageNum, long pageSize) {
        long safePageNum = Math.max(1, pageNum);
        long safePageSize = Math.min(Math.max(1, pageSize), 100);
        Page<SysAdmin> page = new Page<>(safePageNum, safePageSize);
        IPage<SysAdmin> result = sysAdminMapper.selectPage(page);
        List<AdminAccountVO> list = new ArrayList<>();
        for (SysAdmin admin : result.getRecords()) {
            list.add(toVO(admin));
        }
        return new PageResult<>(result.getTotal(), list, result.getCurrent(), result.getSize(),
                result.getPages());
    }

    @Transactional
    public AdminAccountVO create(AdminUpsertRequest request, long operatorId, String ip) {
        String username = normalizeUsername(request.getUsername());
        if (sysAdminMapper.findAnyByUsername(username) != null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "用户名已存在");
        }
        String password = requirePassword(request.getPassword());
        if (password == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "新增管理员必须设置密码");
        }

        SysAdmin admin = new SysAdmin();
        admin.setUsername(username);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(request.getRole());
        admin.setStatus(request.getStatus());
        try {
            sysAdminMapper.insert(admin);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "用户名已存在");
        }
        auditLogService.recordSuccess(operatorId, "ADMIN_CREATE", "sys_admin",
                Long.toString(admin.getId()), ip);
        return toVO(sysAdminMapper.findById(admin.getId()));
    }

    @Transactional
    public AdminAccountVO update(long id, AdminUpsertRequest request, long operatorId, String ip) {
        List<Long> activeManageIds = sysAdminMapper.lockActiveManageIds();
        SysAdmin target = sysAdminMapper.findByIdForUpdate(id);
        if (target == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "管理员不存在");
        }

        String username = normalizeUsername(request.getUsername());
        SysAdmin sameName = sysAdminMapper.findAnyByUsername(username);
        if (sameName != null && !sameName.getId().equals(target.getId())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "用户名已存在");
        }

        boolean targetManage = ROLE_ADMIN_MANAGE.equals(target.getRole())
                && Integer.valueOf(1).equals(target.getStatus());
        boolean staysManage = ROLE_ADMIN_MANAGE.equals(request.getRole())
                && Integer.valueOf(1).equals(request.getStatus());
        if (targetManage && !staysManage && activeManageIds.size() <= 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "至少保留一个启用的超级管理员，不能停用或降级最后一个高权限账号");
        }

        String password = optionalPassword(request.getPassword());
        target.setUsername(username);
        target.setRole(request.getRole());
        target.setStatus(request.getStatus());
        if (password == null) {
            sysAdminMapper.updateProfile(target);
        } else {
            target.setPasswordHash(passwordEncoder.encode(password));
            sysAdminMapper.updateWithPassword(target);
        }

        String operation = password == null ? "ADMIN_UPDATE" : "ADMIN_PASSWORD_RESET";
        auditLogService.recordSuccess(operatorId, operation, "sys_admin",
                Long.toString(target.getId()), ip);
        return toVO(sysAdminMapper.findById(target.getId()));
    }

    @Transactional
    public void delete(long id, long operatorId, String ip) {
        List<Long> manageIds = sysAdminMapper.lockManageIds();
        SysAdmin target = sysAdminMapper.findByIdForUpdate(id);
        if (target == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "管理员不存在");
        }
        if (target.getId() == operatorId) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "不能删除当前登录的管理员");
        }
        if (ROLE_ADMIN_MANAGE.equals(target.getRole()) && manageIds.size() <= 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "不能删除最后一个超级管理员");
        }

        sysAdminMapper.logicDelete(target.getId());
        auditLogService.recordSuccess(operatorId, "ADMIN_DELETE", "sys_admin",
                Long.toString(target.getId()), ip);
    }

    private AdminAccountVO toVO(SysAdmin admin) {
        AdminAccountVO vo = new AdminAccountVO();
        vo.setId(Long.toString(admin.getId()));
        vo.setUsername(admin.getUsername());
        vo.setRole(admin.getRole());
        vo.setStatus(admin.getStatus());
        vo.setCreatedAt(admin.getCreateTime() == null ? null
                : admin.getCreateTime().format(TimeFormats.DATE_TIME));
        return vo;
    }

    private String normalizeUsername(String username) {
        return username == null ? "" : username.trim();
    }

    private String requirePassword(String password) {
        if (password == null || password.isEmpty()) {
            return null;
        }
        if (password.length() < PASSWORD_MIN_LENGTH || password.length() > PASSWORD_MAX_LENGTH) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "密码长度必须为 " + PASSWORD_MIN_LENGTH + "—" + PASSWORD_MAX_LENGTH + " 个字符");
        }
        return password;
    }

    private String optionalPassword(String password) {
        if (password == null || password.isEmpty()) {
            return null;
        }
        return requirePassword(password);
    }
}
