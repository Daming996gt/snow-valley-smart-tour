package com.snowvalley.config;

import com.snowvalley.common.ClientIpResolver;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 访问日志：请求标识、路径、耗时、HTTP 状态与业务码。
 * 查询参数中的密码、令牌等敏感字段统一脱敏，不记录请求体。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AccessLogFilter extends OncePerRequestFilter {

    public static final String REQUEST_ID_ATTRIBUTE = "requestId";
    public static final String BIZ_CODE_ATTRIBUTE = "bizCode";
    public static final String REQUEST_ID_HEADER = "X-Request-Id";

    private static final Logger log = LoggerFactory.getLogger(AccessLogFilter.class);
    private static final Pattern SAFE_REQUEST_ID = Pattern.compile("^[A-Za-z0-9-]{8,64}$");
    private static final Set<String> SENSITIVE_KEYS = Set.of(
            "password", "pwd", "passwd", "token", "access_token", "refresh_token",
            "authorization", "secret", "jwt", "signature"
    );

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String requestId = resolveRequestId(request);
        MDC.put(REQUEST_ID_ATTRIBUTE, requestId);
        request.setAttribute(REQUEST_ID_ATTRIBUTE, requestId);
        response.setHeader(REQUEST_ID_HEADER, requestId);

        long start = System.nanoTime();
        try {
            filterChain.doFilter(request, response);
        } finally {
            long costMs = (System.nanoTime() - start) / 1_000_000L;
            Object bizCode = request.getAttribute(BIZ_CODE_ATTRIBUTE);
            log.info("requestId={} method={} path={} query={} status={} bizCode={} cost={}ms ip={}",
                    requestId,
                    request.getMethod(),
                    request.getRequestURI(),
                    maskQuery(request.getQueryString()),
                    response.getStatus(),
                    bizCode == null ? "-" : bizCode,
                    costMs,
                    ClientIpResolver.resolve(request));
            MDC.remove(REQUEST_ID_ATTRIBUTE);
        }
    }

    private String resolveRequestId(HttpServletRequest request) {
        String header = request.getHeader(REQUEST_ID_HEADER);
        if (header != null && SAFE_REQUEST_ID.matcher(header).matches()) {
            return header;
        }
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }

    private String maskQuery(String query) {
        if (query == null || query.isBlank()) {
            return "-";
        }
        String masked = Arrays.stream(query.split("&"))
                .map(pair -> {
                    int index = pair.indexOf('=');
                    if (index <= 0) {
                        return pair;
                    }
                    String key = pair.substring(0, index);
                    if (SENSITIVE_KEYS.contains(key.toLowerCase(Locale.ROOT))) {
                        return key + "=***";
                    }
                    return pair;
                })
                .reduce((left, right) -> left + "&" + right)
                .orElse("-");
        return masked.length() > 512 ? masked.substring(0, 512) + "..." : masked;
    }
}
