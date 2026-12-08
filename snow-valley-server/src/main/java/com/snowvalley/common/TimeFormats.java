package com.snowvalley.common;

import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;

/**
 * 对外时间格式：Asia/Shanghai，yyyy-MM-dd HH:mm:ss。
 * VO 中的时间字段统一格式化为字符串，避免依赖序列化器默认行为。
 */
public final class TimeFormats {

    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 严格解析：拒绝 2026-02-30 这类日历上不存在的日期。 */
    public static final DateTimeFormatter DATE_TIME_STRICT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss").withResolverStyle(ResolverStyle.STRICT);

    private TimeFormats() {
    }
}
