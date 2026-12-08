package com.snowvalley.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 最小 JWT 实现：仅签发与校验 HS256，严格拒绝其他算法。
 * 载荷包含 typ、sub、role、iat、exp；BIGINT 主体一律以字符串写入 sub。
 */
@Service
public class JwtService {

    public static final String TYPE_GUEST = "GUEST";
    public static final String TYPE_ADMIN = "ADMIN";
    public static final String ROLE_GUEST = "GUEST";
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_ADMIN_MANAGE = "ADMIN_MANAGE";

    private static final String HEADER_JSON = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private static final String HEADER_ENCODED = base64Url(HEADER_JSON.getBytes(StandardCharsets.UTF_8));
    private static final int MAX_TOKEN_LENGTH = 4096;
    private static final long MAX_CLOCK_SKEW_SECONDS = 60;

    private final byte[] secret;
    private final long adminExpirationSeconds;
    private final long guestExpirationSeconds;
    private final ObjectMapper objectMapper;

    public JwtService(@Value("${snowvalley.jwt.secret:}") String secret,
                      @Value("${snowvalley.jwt.expiration-seconds:28800}") long adminExpirationSeconds,
                      @Value("${snowvalley.jwt.guest-expiration-seconds:7200}") long guestExpirationSeconds,
                      ObjectMapper objectMapper) {
        if (secret == null || secret.isBlank() || secret.length() < 32) {
            throw new IllegalStateException("JWT_SECRET 未配置或长度不足 32 个字符，无法启动身份认证");
        }
        if (adminExpirationSeconds <= 0 || guestExpirationSeconds <= 0) {
            throw new IllegalStateException("JWT 有效期配置必须大于 0");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.adminExpirationSeconds = adminExpirationSeconds;
        this.guestExpirationSeconds = guestExpirationSeconds;
        this.objectMapper = objectMapper;
    }

    public IssuedToken issueAdmin(long adminId, String role, int tokenVersion) {
        return issue(TYPE_ADMIN, adminId, role, tokenVersion, adminExpirationSeconds);
    }

    public IssuedToken issueGuest(long guestId) {
        return issue(TYPE_GUEST, guestId, ROLE_GUEST, 0, guestExpirationSeconds);
    }

    public JwtClaims parse(String token) {
        if (token == null || token.isBlank() || token.length() > MAX_TOKEN_LENGTH) {
            throw invalid("令牌格式不正确");
        }

        String[] parts = token.split("\\.", -1);
        if (parts.length != 3 || parts[0].isEmpty() || parts[1].isEmpty() || parts[2].isEmpty()) {
            throw invalid("令牌格式不正确");
        }

        if (!HEADER_ENCODED.equals(parts[0])) {
            throw invalid("不支持的令牌算法");
        }

        byte[] expectedSignature = hmac(parts[0] + "." + parts[1]);
        byte[] actualSignature;
        try {
            actualSignature = Base64.getUrlDecoder().decode(parts[2]);
        } catch (RuntimeException ex) {
            throw invalid("令牌格式不正确");
        }
        if (!MessageDigest.isEqual(expectedSignature, actualSignature)) {
            throw invalid("令牌签名无效");
        }

        Map<?, ?> payload;
        try {
            String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
            payload = objectMapper.readValue(payloadJson, Map.class);
        } catch (Exception ex) {
            throw invalid("令牌载荷不合法");
        }

        String type = asString(payload.get("typ"));
        String subject = asString(payload.get("sub"));
        String role = asString(payload.get("role"));
        Long issuedAt = asLong(payload.get("iat"));
        Long expiresAt = asLong(payload.get("exp"));
        Long tokenVersion = asLong(payload.get("tv"));

        if (type == null || subject == null || role == null || issuedAt == null || expiresAt == null) {
            throw invalid("令牌载荷不完整");
        }
        if (!TYPE_GUEST.equals(type) && !TYPE_ADMIN.equals(type)) {
            throw invalid("令牌类型不合法");
        }
        if (TYPE_GUEST.equals(type) && !ROLE_GUEST.equals(role)) {
            throw invalid("令牌角色不合法");
        }
        if (TYPE_ADMIN.equals(type)
                && !ROLE_ADMIN.equals(role)
                && !ROLE_ADMIN_MANAGE.equals(role)) {
            throw invalid("令牌角色不合法");
        }
        if (!subject.matches("\\d{1,19}")) {
            throw invalid("令牌主体不合法");
        }

        long subjectId;
        try {
            subjectId = Long.parseLong(subject);
        } catch (NumberFormatException ex) {
            throw invalid("令牌主体不合法");
        }
        if (subjectId <= 0) {
            throw invalid("令牌主体不合法");
        }

        long now = Instant.now().getEpochSecond();
        if (issuedAt > now + MAX_CLOCK_SKEW_SECONDS) {
            throw invalid("令牌签发时间无效");
        }
        if (expiresAt <= now) {
            throw invalid("登录已过期，请重新登录");
        }
        if (expiresAt <= issuedAt) {
            throw invalid("令牌有效期无效");
        }
        int version = tokenVersion == null ? 0 : Math.toIntExact(tokenVersion);
        if (version < 0) {
            throw invalid("令牌版本无效");
        }

        return new JwtClaims(type, subjectId, role, version);
    }

    private IssuedToken issue(String type, long subjectId, String role, int tokenVersion,
                              long expiresInSeconds) {
        long now = Instant.now().getEpochSecond();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("typ", type);
        payload.put("sub", Long.toString(subjectId));
        payload.put("role", role);
        payload.put("tv", tokenVersion);
        payload.put("iat", now);
        payload.put("exp", now + expiresInSeconds);

        String payloadJson;
        try {
            payloadJson = objectMapper.writeValueAsString(payload);
        } catch (Exception ex) {
            throw new IllegalStateException("无法生成 JWT 载荷", ex);
        }

        String signingInput = HEADER_ENCODED + "." + base64Url(payloadJson.getBytes(StandardCharsets.UTF_8));
        String signature = base64Url(hmac(signingInput));
        return new IssuedToken(signingInput + "." + signature, expiresInSeconds);
    }

    private byte[] hmac(String signingInput) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(signingInput.getBytes(StandardCharsets.US_ASCII));
        } catch (Exception ex) {
            throw new IllegalStateException("JWT 签名计算失败", ex);
        }
    }

    private static String base64Url(byte[] value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private static String asString(Object value) {
        if (value instanceof String text && !text.isBlank()) {
            return text;
        }
        return null;
    }

    private static Long asLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return null;
    }

    private static TokenValidationException invalid(String message) {
        return new TokenValidationException(message);
    }

    public record IssuedToken(String token, long expiresIn) {
    }
}
