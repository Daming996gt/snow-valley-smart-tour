package com.snowvalley.common;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

/**
 * 接口时间参数解析与范围校验。
 * 历史与趋势接口强制时间范围，跨度上限 31 天；格式非法时返回 400。
 */
public final class TimeParams {

    public static final long MAX_SPAN_DAYS = 31L;

    private TimeParams() {
    }

    public static LocalDateTime parseRequired(String field, String value) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, field + " 不能为空");
        }
        return parse(field, value);
    }

    public static LocalDateTime parseOptional(String field, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return parse(field, value);
    }

    public static void requireValidRange(LocalDateTime start, LocalDateTime end) {
        if (start.isAfter(end)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "startTime 不能晚于 endTime");
        }
        if (ChronoUnit.SECONDS.between(start, end) > MAX_SPAN_DAYS * 24 * 3600) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "时间跨度不能超过 31 天");
        }
    }

    private static LocalDateTime parse(String field, String value) {
        try {
            return LocalDateTime.parse(value.trim(), TimeFormats.DATE_TIME_STRICT);
        } catch (DateTimeParseException ex) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    field + " 必须为 yyyy-MM-dd HH:mm:ss 格式的合法时间");
        }
    }
}
