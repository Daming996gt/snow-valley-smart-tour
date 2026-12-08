package com.snowvalley.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 启动配置校验。
 * 正式环境（prod）缺失数据库凭据、JWT 密钥或 CORS 来源时直接终止启动并给出明确原因；
 * 开发/演示环境仅告警，便于本地在未配置全部环境变量时先启动骨架。
 */
@Component
public class StartupConfigValidator {

    private static final Logger log = LoggerFactory.getLogger(StartupConfigValidator.class);

    private static final int MIN_JWT_SECRET_LENGTH = 32;

    private final Environment environment;

    public StartupConfigValidator(Environment environment) {
        this.environment = environment;
    }

    @PostConstruct
    public void validate() {
        boolean prod = isProd();

        List<String> problems = new ArrayList<>();

        String jwtSecret = value("snowvalley.jwt.secret");
        if (jwtSecret.isBlank() || jwtSecret.length() < MIN_JWT_SECRET_LENGTH) {
            problems.add("JWT_SECRET 缺失或长度不足 " + MIN_JWT_SECRET_LENGTH + " 个字符");
        }

        String allowedOrigins = value("snowvalley.cors.allowed-origins");
        if (allowedOrigins.isBlank()) {
            problems.add("CORS_ALLOWED_ORIGINS 未配置（管理端来源）");
        }

        String dbUrl = value("spring.datasource.url");
        String dbUsername = value("spring.datasource.username");
        String dbPassword = value("spring.datasource.password");
        if (dbUrl.isBlank()) {
            problems.add("DB_URL 未配置");
        }
        if (dbUsername.isBlank()) {
            problems.add("DB_USERNAME 未配置");
        }
        if (dbPassword.isBlank()) {
            problems.add("DB_PASSWORD 未配置");
        }

        if (prod) {
            if (!problems.isEmpty()) {
                throw new IllegalStateException(
                        "正式环境配置不完整，拒绝启动：" + String.join("；", problems)
                                + "。请通过环境变量注入后重试。");
            }
            log.info("Startup configuration validated for prod profile");
            return;
        }

        problems.forEach(problem -> log.warn("Startup configuration warning: {}", problem));
    }

    private boolean isProd() {
        String[] profiles = environment.getActiveProfiles();
        if (profiles.length == 0) {
            profiles = environment.getDefaultProfiles();
        }
        return Arrays.asList(profiles).contains("prod");
    }

    private String value(String key) {
        return environment.getProperty(key, "").trim();
    }
}
