package com.snowvalley.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;
import java.util.List;

/**
 * 跨域配置：只允许显式配置的管理端来源，禁止使用通配符。
 * 配置项 snowvalley.cors.allowed-origins 为逗号分隔的完整 Origin，例如 https://admin.example.com。
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    private static final Logger log = LoggerFactory.getLogger(CorsConfig.class);

    private final List<String> allowedOrigins;

    public CorsConfig(@Value("${snowvalley.cors.allowed-origins:}") String allowedOrigins) {
        this.allowedOrigins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();

        if (this.allowedOrigins.contains("*")) {
            throw new IllegalStateException(
                    "CORS 配置不允许使用通配符 *，请在 snowvalley.cors.allowed-origins 中显式列出管理端来源");
        }
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        if (allowedOrigins.isEmpty()) {
            log.warn("CORS disabled: snowvalley.cors.allowed-origins is empty");
            return;
        }

        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigins.toArray(new String[0]))
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .exposedHeaders(AccessLogFilter.REQUEST_ID_HEADER)
                .allowCredentials(true)
                .maxAge(3600);
    }
}
