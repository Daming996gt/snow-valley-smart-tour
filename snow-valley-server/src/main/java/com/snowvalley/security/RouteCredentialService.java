package com.snowvalley.security;

import com.snowvalley.common.BusinessException;
import com.snowvalley.common.ResultCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 推荐快照凭据：后端对推荐输入、数据版本与结果摘要做 HMAC-SHA256 签名并设置有效期。
 *
 * <p>推荐接口只读不落库，但返回的每条方案都带一个签名凭据。保存时后端校验签名与
 * 有效期，再逐项比对请求中的算法数值与凭据内快照，避免把前端任意 totalCost 或
 * 项目顺序当作可信算法结果。凭据不依赖 Redis，有效期默认 30 分钟。</p>
 */
@Service
public class RouteCredentialService {

    private static final int VERSION = 1;
    private static final int MAX_TOKEN_LENGTH = 8192;
    private static final long MAX_CLOCK_SKEW_SECONDS = 60;
    private static final int MAX_STOPS = 8;
    private static final Set<String> PREFERENCES =
            Set.of("BALANCED", "LESS_QUEUE", "LESS_WALK", "AVOID_CROWD");
    private static final Set<String> SOURCES = Set.of("MOCK", "MANUAL", "DEVICE");
    private static final Set<String> SCENARIOS =
            Set.of("NORMAL", "WEEKEND_PEAK", "HOLIDAY_JAM");
    private static final Set<String> CROWD_LEVELS =
            Set.of("SMOOTH", "MODERATE", "CROWDED", "HIGHLY_CROWDED");

    private final byte[] signingKey;
    private final long ttlSeconds;
    private final ObjectMapper objectMapper;

    public RouteCredentialService(@Value("${snowvalley.jwt.secret:}") String jwtSecret,
                                  @Value("${snowvalley.route.save-credential-seconds:1800}")
                                  long ttlSeconds,
                                  ObjectMapper objectMapper) {
        if (jwtSecret == null || jwtSecret.isBlank() || jwtSecret.length() < 32) {
            throw new IllegalStateException("JWT_SECRET 未配置或长度不足 32 个字符，无法签发推荐凭据");
        }
        if (ttlSeconds <= 0) {
            throw new IllegalStateException("推荐凭据有效期必须大于 0");
        }
        this.signingKey = deriveKey("route-save-v1:" + jwtSecret);
        this.ttlSeconds = ttlSeconds;
        this.objectMapper = objectMapper;
    }

    public String issue(Input input, Snapshot snapshot, Plan plan) {
        long now = Instant.now().getEpochSecond();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("v", VERSION);
        payload.put("rid", UUID.randomUUID().toString());
        payload.put("iat", now);
        payload.put("exp", now + ttlSeconds);
        payload.put("in", inputToMap(input));
        payload.put("snap", snapshotToMap(snapshot));
        payload.put("plan", planToMap(plan));
        payload.put("dig", digest(plan));

        String payloadJson;
        try {
            payloadJson = objectMapper.writeValueAsString(payload);
        } catch (Exception ex) {
            throw new IllegalStateException("无法生成推荐凭据", ex);
        }
        String payloadSegment = base64Url(payloadJson.getBytes(StandardCharsets.UTF_8));
        return payloadSegment + "." + base64Url(hmac(payloadSegment));
    }

    public String tokenHash(String token) {
        return sha256Hex(token == null ? "" : token);
    }

    public Credential verify(String token) {
        if (token == null || token.isBlank() || token.length() > MAX_TOKEN_LENGTH) {
            throw invalid("推荐凭据格式不正确，请重新生成路线");
        }
        String[] parts = token.split("\\.", -1);
        if (parts.length != 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
            throw invalid("推荐凭据格式不正确，请重新生成路线");
        }
        byte[] actualSignature;
        try {
            actualSignature = Base64.getUrlDecoder().decode(parts[1]);
        } catch (RuntimeException ex) {
            throw invalid("推荐凭据格式不正确，请重新生成路线");
        }
        if (!MessageDigest.isEqual(hmac(parts[0]), actualSignature)) {
            throw invalid("推荐凭据签名无效，请重新生成路线");
        }

        Map<?, ?> payload;
        try {
            payload = objectMapper.readValue(
                    new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8),
                    Map.class);
        } catch (Exception ex) {
            throw invalid("推荐凭据内容不合法，请重新生成路线");
        }

        long version = asLong(payload.get("v"), -1L);
        long issuedAt = asLong(payload.get("iat"), -1L);
        long expiresAt = asLong(payload.get("exp"), -1L);
        long now = Instant.now().getEpochSecond();
        if (version != VERSION) {
            throw invalid("推荐凭据版本不支持，请重新生成路线");
        }
        if (issuedAt < 0 || expiresAt <= issuedAt || issuedAt > now + MAX_CLOCK_SKEW_SECONDS) {
            throw invalid("推荐凭据时间无效，请重新生成路线");
        }
        if (expiresAt <= now) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "推荐凭据已过期，请重新生成路线后再保存");
        }

        Input input = parseInput(asMap(payload.get("in")));
        Snapshot snapshot = parseSnapshot(asMap(payload.get("snap")));
        Plan plan = parsePlan(asMap(payload.get("plan")));
        String digest = asString(payload.get("dig"));
        if (digest == null || !digest.equals(digest(plan))) {
            throw invalid("推荐凭据结果摘要不匹配，请重新生成路线");
        }
        return new Credential(asString(payload.get("rid")), issuedAt, expiresAt,
                input, snapshot, plan, digest);
    }

    public byte[] hmac(String signingInput) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(signingKey, "HmacSHA256"));
            return mac.doFinal(signingInput.getBytes(StandardCharsets.US_ASCII));
        } catch (Exception ex) {
            throw new IllegalStateException("推荐凭据签名计算失败", ex);
        }
    }

    private Input parseInput(Map<?, ?> map) {
        String startAreaId = asString(map.get("startAreaId"));
        String preference = asString(map.get("preference"));
        Integer maxDuration = asInteger(map.get("maxDuration"));
        List<String> attractionIds = asStringList(map.get("attractionIds"));
        if (startAreaId == null || !startAreaId.matches("^[0-9]+$")
                || preference == null || !PREFERENCES.contains(preference)
                || maxDuration == null || maxDuration < 30 || maxDuration > 480
                || attractionIds.isEmpty() || attractionIds.size() > MAX_STOPS) {
            throw invalid("推荐凭据输入参数不合法，请重新生成路线");
        }
        return new Input(startAreaId, preference, maxDuration, attractionIds);
    }

    private Snapshot parseSnapshot(Map<?, ?> map) {
        String scenarioId = asString(map.get("scenarioId"));
        String dataSource = asString(map.get("dataSource"));
        Integer scenarioRevision = asInteger(map.get("scenarioRevision"));
        String algorithmVersion = asString(map.get("algorithmVersion"));
        String graphVersion = asString(map.get("graphVersion"));
        String computedAt = asString(map.get("computedAt"));
        if (scenarioId == null || !SCENARIOS.contains(scenarioId)
                || dataSource == null || !SOURCES.contains(dataSource)
                || algorithmVersion == null || graphVersion == null || computedAt == null) {
            throw invalid("推荐凭据数据版本不合法，请重新生成路线");
        }
        return new Snapshot(scenarioId, dataSource, scenarioRevision,
                algorithmVersion, graphVersion, computedAt);
    }

    private Plan parsePlan(Map<?, ?> map) {
        String routeName = asString(map.get("routeName"));
        String appliedPreference = asString(map.get("appliedPreference"));
        Integer totalWait = asInteger(map.get("totalWaitMinutes"));
        Integer totalWalk = asInteger(map.get("totalWalkMinutes"));
        BigDecimal crowdCost = asDecimal(map.get("crowdCost"));
        BigDecimal totalCost = asDecimal(map.get("totalCost"));
        if (routeName == null || appliedPreference == null || !PREFERENCES.contains(appliedPreference)
                || totalWait == null || totalWait < 0 || totalWalk == null || totalWalk < 0
                || crowdCost == null || totalCost == null
                || crowdCost.compareTo(BigDecimal.ZERO) < 0
                || crowdCost.compareTo(BigDecimal.ONE) > 0
                || totalCost.compareTo(BigDecimal.ZERO) < 0
                || totalCost.compareTo(BigDecimal.ONE) > 0) {
            throw invalid("推荐凭据结果不合法，请重新生成路线");
        }
        List<?> rawStops = map.get("stops") instanceof List<?> list ? list : List.of();
        if (rawStops.isEmpty() || rawStops.size() > MAX_STOPS) {
            throw invalid("推荐凭据结果不合法，请重新生成路线");
        }
        List<Stop> stops = new ArrayList<>();
        for (int i = 0; i < rawStops.size(); i++) {
            Map<?, ?> item = asMap(rawStops.get(i));
            String attractionId = asString(item.get("attractionId"));
            Integer sequence = asInteger(item.get("sequence"));
            Integer waitMinutes = asInteger(item.get("waitMinutes"));
            String crowdLevel = asString(item.get("crowdLevel"));
            Integer walk = asInteger(item.get("walkMinutesFromPrevious"));
            String dataQuality = asString(item.get("dataQuality"));
            if (attractionId == null || !attractionId.matches("^[0-9]+$")
                    || sequence == null || sequence != i + 1
                    || (waitMinutes != null && waitMinutes < 0)
                    || (crowdLevel != null && !CROWD_LEVELS.contains(crowdLevel))
                    || walk == null || walk < 0
                    || (!"KNOWN".equals(dataQuality) && !"UNKNOWN".equals(dataQuality))) {
                throw invalid("推荐凭据结果不合法，请重新生成路线");
            }
            stops.add(new Stop(attractionId, sequence, waitMinutes, crowdLevel, walk, dataQuality,
                    asString(item.get("name")), asString(item.get("areaId")),
                    asString(item.get("areaCode")), asString(item.get("areaName"))));
        }
        return new Plan(routeName, appliedPreference, totalWait, totalWalk,
                crowdCost, totalCost, stops);
    }

    private Map<String, Object> inputToMap(Input input) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("startAreaId", input.startAreaId());
        map.put("preference", input.preference());
        map.put("maxDuration", input.maxDuration());
        map.put("attractionIds", input.attractionIds());
        return map;
    }

    private Map<String, Object> snapshotToMap(Snapshot snapshot) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("scenarioId", snapshot.scenarioId());
        map.put("dataSource", snapshot.dataSource());
        map.put("scenarioRevision", snapshot.scenarioRevision());
        map.put("algorithmVersion", snapshot.algorithmVersion());
        map.put("graphVersion", snapshot.graphVersion());
        map.put("computedAt", snapshot.computedAt());
        return map;
    }

    private Map<String, Object> planToMap(Plan plan) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("routeName", plan.routeName());
        map.put("appliedPreference", plan.appliedPreference());
        map.put("totalWaitMinutes", plan.totalWaitMinutes());
        map.put("totalWalkMinutes", plan.totalWalkMinutes());
        map.put("crowdCost", normalizeCost(plan.crowdCost()));
        map.put("totalCost", normalizeCost(plan.totalCost()));
        List<Map<String, Object>> stops = new ArrayList<>();
        for (Stop stop : plan.stops()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("attractionId", stop.attractionId());
            item.put("sequence", stop.sequence());
            item.put("waitMinutes", stop.waitMinutes());
            item.put("crowdLevel", stop.crowdLevel());
            item.put("walkMinutesFromPrevious", stop.walkMinutesFromPrevious());
            item.put("dataQuality", stop.dataQuality());
            item.put("name", stop.name());
            item.put("areaId", stop.areaId());
            item.put("areaCode", stop.areaCode());
            item.put("areaName", stop.areaName());
            stops.add(item);
        }
        map.put("stops", stops);
        return map;
    }

    private String digest(Plan plan) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("appliedPreference", plan.appliedPreference());
        map.put("totalWaitMinutes", plan.totalWaitMinutes());
        map.put("totalWalkMinutes", plan.totalWalkMinutes());
        map.put("crowdCost", normalizeCost(plan.crowdCost()));
        map.put("totalCost", normalizeCost(plan.totalCost()));
        List<Map<String, Object>> stops = new ArrayList<>();
        for (Stop stop : plan.stops()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("attractionId", stop.attractionId());
            item.put("sequence", stop.sequence());
            item.put("waitMinutes", stop.waitMinutes());
            item.put("crowdLevel", stop.crowdLevel());
            item.put("walkMinutesFromPrevious", stop.walkMinutesFromPrevious());
            item.put("dataQuality", stop.dataQuality());
            stops.add(item);
        }
        map.put("stops", stops);
        try {
            return sha256Hex(objectMapper.writeValueAsString(map));
        } catch (Exception ex) {
            throw new IllegalStateException("无法计算结果摘要", ex);
        }
    }

    private static String normalizeCost(BigDecimal value) {
        return value.setScale(4, RoundingMode.HALF_UP).toPlainString();
    }

    private static byte[] deriveKey(String material) {
        try {
            return MessageDigest.getInstance("SHA-256")
                    .digest(material.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            throw new IllegalStateException("无法初始化推荐凭据密钥", ex);
        }
    }

    private static String sha256Hex(String value) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                builder.append(Character.forDigit((b >> 4) & 0xF, 16));
                builder.append(Character.forDigit(b & 0xF, 16));
            }
            return builder.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("无法计算摘要", ex);
        }
    }

    private static String base64Url(byte[] value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private static Map<?, ?> asMap(Object value) {
        if (value instanceof Map<?, ?> map) {
            return map;
        }
        throw invalid("推荐凭据内容不合法，请重新生成路线");
    }

    private static String asString(Object value) {
        if (value instanceof String text && !text.isBlank()) {
            return text;
        }
        return null;
    }

    private static long asLong(Object value, long fallback) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return fallback;
    }

    private static Integer asInteger(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        return null;
    }

    private static BigDecimal asDecimal(Object value) {
        if (value instanceof Number number) {
            return new BigDecimal(number.toString());
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return new BigDecimal(text);
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        return null;
    }

    private static List<String> asStringList(Object value) {
        List<String> result = new ArrayList<>();
        if (value instanceof List<?> list) {
            for (Object item : list) {
                String text = asString(item);
                if (text == null) {
                    return List.of();
                }
                result.add(text);
            }
        }
        return result;
    }

    private static BusinessException invalid(String message) {
        return new BusinessException(ResultCode.BAD_REQUEST, message);
    }

    public record Input(String startAreaId, String preference, int maxDuration,
                        List<String> attractionIds) {
    }

    public record Snapshot(String scenarioId, String dataSource, Integer scenarioRevision,
                           String algorithmVersion, String graphVersion, String computedAt) {
    }

    public record Plan(String routeName, String appliedPreference, int totalWaitMinutes,
                       int totalWalkMinutes, BigDecimal crowdCost, BigDecimal totalCost,
                       List<Stop> stops) {
    }

    public record Stop(String attractionId, int sequence, Integer waitMinutes,
                       String crowdLevel, int walkMinutesFromPrevious, String dataQuality,
                       String name, String areaId, String areaCode, String areaName) {
    }

    public record Credential(String recommendId, long issuedAt, long expiresAt,
                             Input input, Snapshot snapshot, Plan plan, String digest) {
    }
}
