package com.snowvalley.service;

import com.snowvalley.common.BusinessException;
import com.snowvalley.common.ResultCode;
import com.snowvalley.common.TimeFormats;
import com.snowvalley.entity.OperationLog;
import com.snowvalley.entity.SysAdmin;
import com.snowvalley.entity.SysUser;
import com.snowvalley.mapper.OperationLogMapper;
import com.snowvalley.mapper.SysAdminMapper;
import com.snowvalley.mapper.SysUserMapper;
import com.snowvalley.security.JwtClaims;
import com.snowvalley.security.JwtService;
import com.snowvalley.security.TokenValidationException;
import com.snowvalley.vo.AdminSessionVO;
import com.snowvalley.vo.AuthSessionVO;
import com.snowvalley.vo.GuestProfileVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 身份服务：管理员密码校验与登录审计、匿名游客创建或恢复。
 * 所有身份均以数据库记录为准，不接受前端传入的 userId、openid 或角色。
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private static final String BEARER_PREFIX = "Bearer ";
    private static final int NICKNAME_MAX_LENGTH = 64;
    private static final String DEFAULT_NICKNAME = "游客";

    private final SysAdminMapper sysAdminMapper;
    private final SysUserMapper sysUserMapper;
    private final OperationLogMapper operationLogMapper;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthService(SysAdminMapper sysAdminMapper,
                       SysUserMapper sysUserMapper,
                       OperationLogMapper operationLogMapper,
                       JwtService jwtService) {
        this.sysAdminMapper = sysAdminMapper;
        this.sysUserMapper = sysUserMapper;
        this.operationLogMapper = operationLogMapper;
        this.jwtService = jwtService;
    }

    public AdminSessionVO login(String username, String rawPassword, String ip) {
        String normalizedUsername = username == null ? "" : username.trim();
        SysAdmin admin = sysAdminMapper.findByUsername(normalizedUsername);
        if (admin == null) {
            log.warn("Admin login failed: unknown username='{}' ip={}", safeForLog(normalizedUsername), ip);
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
        }

        if (!passwordEncoder.matches(rawPassword, admin.getPasswordHash())) {
            auditLogin(admin, "FAILURE", ip);
            log.warn("Admin login failed: credential mismatch adminId={} ip={}", admin.getId(), ip);
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
        }

        if (!Integer.valueOf(1).equals(admin.getStatus())) {
            auditLogin(admin, "FAILURE", ip);
            log.warn("Admin login blocked: disabled adminId={} ip={}", admin.getId(), ip);
            throw new BusinessException(ResultCode.UNAUTHORIZED, "账号已停用，请联系管理员");
        }

        int tokenVersion = admin.getTokenVersion() == null ? 0 : admin.getTokenVersion();
        JwtService.IssuedToken issued = jwtService.issueAdmin(
                admin.getId(), admin.getRole(), tokenVersion);
        auditLogin(admin, "SUCCESS", ip);
        return new AdminSessionVO(
                Long.toString(admin.getId()),
                admin.getUsername(),
                admin.getRole(),
                issued.token(),
                "Bearer",
                issued.expiresIn()
        );
    }

    public AuthSessionVO createGuestSession(String nickname, String authorization) {
        Long existingId = resolveGuestId(authorization);
        if (existingId != null) {
            SysUser existing = sysUserMapper.findById(existingId);
            if (existing != null && Integer.valueOf(1).equals(existing.getIsAnonymous())) {
                JwtService.IssuedToken issued = jwtService.issueGuest(existing.getId());
                return new AuthSessionVO(
                        Long.toString(existing.getId()),
                        issued.token(),
                        "Bearer",
                        issued.expiresIn()
                );
            }
        }

        SysUser user = new SysUser();
        user.setNickname(normalizeNickname(nickname));
        sysUserMapper.insertAnonymous(user);
        if (user.getId() == null) {
            throw new IllegalStateException("游客身份创建失败");
        }

        JwtService.IssuedToken issued = jwtService.issueGuest(user.getId());
        return new AuthSessionVO(
                Long.toString(user.getId()),
                issued.token(),
                "Bearer",
                issued.expiresIn()
        );
    }

    public GuestProfileVO getGuestProfile(long userId) {
        SysUser user = sysUserMapper.findById(userId);
        if (user == null || !Integer.valueOf(1).equals(user.getIsAnonymous())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "游客身份已失效，请重新进入");
        }

        String createdAt = user.getCreateTime() == null
                ? ""
                : user.getCreateTime().format(TimeFormats.DATE_TIME);
        return new GuestProfileVO(
                Long.toString(user.getId()),
                user.getNickname(),
                true,
                createdAt
        );
    }

    private Long resolveGuestId(String authorization) {
        if (authorization == null
                || authorization.length() <= BEARER_PREFIX.length()
                || !authorization.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            return null;
        }
        try {
            JwtClaims claims = jwtService.parse(authorization.substring(BEARER_PREFIX.length()).trim());
            return JwtService.TYPE_GUEST.equals(claims.type()) ? claims.subjectId() : null;
        } catch (TokenValidationException ex) {
            return null;
        }
    }

    private void auditLogin(SysAdmin admin, String result, String ip) {
        OperationLog entry = new OperationLog();
        entry.setAdminId(admin.getId());
        entry.setOperation("LOGIN");
        entry.setTargetType("ADMIN");
        entry.setTargetId(Long.toString(admin.getId()));
        entry.setResult(result);
        entry.setIp(ip);
        try {
            operationLogMapper.insert(entry);
        } catch (RuntimeException ex) {
            log.error("Failed to persist login audit adminId={} result={}", admin.getId(), result, ex);
        }
    }

    private String normalizeNickname(String nickname) {
        String value = nickname == null ? "" : nickname.trim();
        if (value.isEmpty()) {
            return DEFAULT_NICKNAME;
        }
        return value.length() > NICKNAME_MAX_LENGTH
                ? value.substring(0, NICKNAME_MAX_LENGTH)
                : value;
    }

    private String safeForLog(String value) {
        if (value == null) {
            return "";
        }
        String sanitized = value.replace('\r', '_').replace('\n', '_');
        return sanitized.length() > 64 ? sanitized.substring(0, 64) : sanitized;
    }
}
