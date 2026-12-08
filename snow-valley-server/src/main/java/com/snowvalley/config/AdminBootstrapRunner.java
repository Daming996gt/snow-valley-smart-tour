package com.snowvalley.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 使用环境变量初始化首个管理员账号，数据库中只保存 BCrypt 哈希。
 * 未配置账号或密码时跳过，不生成任何默认口令。
 */
@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final JdbcTemplate jdbcTemplate;
    private final String initUsername;
    private final String initPassword;

    public AdminBootstrapRunner(JdbcTemplate jdbcTemplate,
                                @Value("${snowvalley.admin.init-username:}") String initUsername,
                                @Value("${snowvalley.admin.init-password:}") String initPassword) {
        this.jdbcTemplate = jdbcTemplate;
        this.initUsername = initUsername;
        this.initPassword = initPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (initUsername == null || initUsername.isBlank()
                || initPassword == null || initPassword.isBlank()) {
            log.info("Admin bootstrap skipped: ADMIN_INIT_USERNAME / ADMIN_INIT_PASSWORD not set");
            return;
        }

        Integer existing = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_admin WHERE username = ?",
                Integer.class,
                initUsername
        );

        if (existing != null && existing > 0) {
            log.info("Admin bootstrap skipped: account '{}' already exists", initUsername);
            return;
        }

        String passwordHash = new BCryptPasswordEncoder().encode(initPassword);
        jdbcTemplate.update(
                "INSERT INTO sys_admin (username, password_hash, role, status) VALUES (?, ?, 'ADMIN_MANAGE', 1)",
                initUsername,
                passwordHash
        );
        log.info("Admin account '{}' initialized from environment variables", initUsername);
    }
}
