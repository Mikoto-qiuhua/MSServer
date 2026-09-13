package org.qiuhua.server.utils;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class TimeUtils {


    /** 默认日期时间格式：yyyy-MM-dd HH:mm:ss */
    public static final String DEFAULT_DATETIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    /** 默认日期格式：yyyy-MM-dd */
    public static final String DEFAULT_DATE_PATTERN = "yyyy-MM-dd";

    /** 默认时间格式：HH:mm:ss */
    public static final String DEFAULT_TIME_PATTERN = "HH:mm:ss";

    /** 带毫秒的日期时间格式：yyyy-MM-dd HH:mm:ss.SSS */
    public static final String DATETIME_MS_PATTERN = "yyyy-MM-dd HH:mm:ss.SSS";

    /** 紧凑日期时间格式：yyyyMMddHHmmss */
    public static final String COMPACT_DATETIME_PATTERN = "yyyyMMddHHmmss";

    /** 紧凑日期格式：yyyyMMdd */
    public static final String COMPACT_DATE_PATTERN = "yyyyMMdd";

    /** 紧凑时间格式：HHmmss */
    public static final String COMPACT_TIME_PATTERN = "HHmmss";

    /** ISO日期时间格式 */
    public static final String ISO_DATETIME_PATTERN = "yyyy-MM-dd'T'HH:mm:ss.SSSXXX";

    /** 中文日期时间格式 */
    public static final String CN_DATETIME_PATTERN = "yyyy年MM月dd日 HH时mm分ss秒";

    /** 中文日期格式 */
    public static final String CN_DATE_PATTERN = "yyyy年MM月dd日";

    /** 默认时区（系统默认时区） */
    public static final ZoneId DEFAULT_ZONE_ID = ZoneId.systemDefault();

    // ==================== DateTimeFormatter 缓存（线程安全） ====================

    /**
     * DateTimeFormatter缓存
     * DateTimeFormatter本身是线程安全的，可以直接缓存
     */
    private static final Map<String, DateTimeFormatter> FORMATTER_CACHE = new ConcurrentHashMap<>();

    /**
     * 获取DateTimeFormatter实例（线程安全）
     */
    private static DateTimeFormatter getFormatter(String pattern) {
        return FORMATTER_CACHE.computeIfAbsent(pattern,
                k -> DateTimeFormatter.ofPattern(pattern));
    }

    // ==================== 时间戳转LocalDateTime ====================

    /**
     * 将时间戳转换为LocalDateTime
     * @param timestamp 时间戳（毫秒）
     * @return LocalDateTime对象
     */
    public static LocalDateTime ofTimestamp(long timestamp) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), DEFAULT_ZONE_ID);
    }

    /**
     * 将时间戳转换为LocalDateTime（指定时区）
     * @param timestamp 时间戳（毫秒）
     * @param zoneId 时区
     * @return LocalDateTime对象
     */
    public static LocalDateTime ofTimestamp(long timestamp, ZoneId zoneId) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), zoneId);
    }

    // ==================== LocalDateTime转时间戳 ====================

    /**
     * 将LocalDateTime转换为时间戳
     * @param dateTime LocalDateTime对象
     * @return 时间戳（毫秒）
     */
    public static long toTimestamp(LocalDateTime dateTime) {
        return dateTime.atZone(DEFAULT_ZONE_ID).toInstant().toEpochMilli();
    }

    /**
     * 将LocalDateTime转换为时间戳（指定时区）
     * @param dateTime LocalDateTime对象
     * @param zoneId 时区
     * @return 时间戳（毫秒）
     */
    public static long toTimestamp(LocalDateTime dateTime, ZoneId zoneId) {
        return dateTime.atZone(zoneId).toInstant().toEpochMilli();
    }

    // ==================== LocalDateTime转字符串 ====================

    /**
     * 将LocalDateTime转换为指定格式的字符串
     * @param dateTime LocalDateTime对象
     * @param pattern 格式模式
     * @return 格式化后的字符串
     */
    public static String format(LocalDateTime dateTime, String pattern) {
        if (dateTime == null) {
            return null;
        }
        DateTimeFormatter formatter = getFormatter(pattern);
        return dateTime.format(formatter);
    }

    /**
     * 将LocalDateTime转换为默认格式字符串（yyyy-MM-dd HH:mm:ss）
     * @param dateTime LocalDateTime对象
     * @return 格式化后的字符串
     */
    public static String format(LocalDateTime dateTime) {
        return format(dateTime, DEFAULT_DATETIME_PATTERN);
    }

    /**
     * 将LocalDateTime转换为日期字符串（yyyy-MM-dd）
     * @param dateTime LocalDateTime对象
     * @return 日期字符串
     */
    public static String formatDate(LocalDateTime dateTime) {
        return format(dateTime, DEFAULT_DATE_PATTERN);
    }

    /**
     * 将LocalDateTime转换为时间字符串（HH:mm:ss）
     * @param dateTime LocalDateTime对象
     * @return 时间字符串
     */
    public static String formatTime(LocalDateTime dateTime) {
        return format(dateTime, DEFAULT_TIME_PATTERN);
    }

    /**
     * 将LocalDateTime转换为中文格式字符串
     * @param dateTime LocalDateTime对象
     * @return 中文格式字符串
     */
    public static String formatChinese(LocalDateTime dateTime) {
        return format(dateTime, CN_DATETIME_PATTERN);
    }

    // ==================== 字符串转LocalDateTime ====================

    /**
     * 将字符串解析为LocalDateTime
     * @param dateStr 日期时间字符串
     * @param pattern 格式模式
     * @return LocalDateTime对象
     * @throws DateTimeParseException 解析失败时抛出
     */
    public static LocalDateTime parse(String dateStr, String pattern) {
        DateTimeFormatter formatter = getFormatter(pattern);
        return LocalDateTime.parse(dateStr, formatter);
    }

    /**
     * 将默认格式的字符串解析为LocalDateTime（yyyy-MM-dd HH:mm:ss）
     * @param dateStr 日期时间字符串
     * @return LocalDateTime对象
     * @throws DateTimeParseException 解析失败时抛出
     */
    public static LocalDateTime parse(String dateStr) {
        return parse(dateStr, DEFAULT_DATETIME_PATTERN);
    }

    /**
     * 将字符串解析为LocalDateTime（解析失败返回null）
     * @param dateStr 日期时间字符串
     * @param pattern 格式模式
     * @return LocalDateTime对象，解析失败返回null
     */
    public static LocalDateTime parseSafe(String dateStr, String pattern) {
        try {
            return parse(dateStr, pattern);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /**
     * 将默认格式的字符串解析为LocalDateTime（解析失败返回null）
     * @param dateStr 日期时间字符串
     * @return LocalDateTime对象，解析失败返回null
     */
    public static LocalDateTime parseSafe(String dateStr) {
        return parseSafe(dateStr, DEFAULT_DATETIME_PATTERN);
    }

    // ==================== 时间戳与字符串互转（便捷方法） ====================

    /**
     * 将时间戳转换为指定格式的字符串
     * @param timestamp 时间戳（毫秒）
     * @param pattern 格式模式
     * @return 格式化后的字符串
     */
    public static String timestampToString(long timestamp, String pattern) {
        return format(ofTimestamp(timestamp), pattern);
    }

    /**
     * 将时间戳转换为默认格式的字符串
     * @param timestamp 时间戳（毫秒）
     * @return 格式化后的字符串
     */
    public static String timestampToString(long timestamp) {
        return format(ofTimestamp(timestamp));
    }

    /**
     * 将字符串解析为时间戳
     * @param dateStr 日期时间字符串
     * @param pattern 格式模式
     * @return 时间戳（毫秒）
     * @throws DateTimeParseException 解析失败时抛出
     */
    public static long stringToTimestamp(String dateStr, String pattern) {
        return toTimestamp(parse(dateStr, pattern));
    }

    /**
     * 将默认格式的字符串解析为时间戳
     * @param dateStr 日期时间字符串
     * @return 时间戳（毫秒）
     * @throws DateTimeParseException 解析失败时抛出
     */
    public static long stringToTimestamp(String dateStr) {
        return toTimestamp(parse(dateStr));
    }

    /**
     * 将字符串解析为时间戳（解析失败返回null）
     * @param dateStr 日期时间字符串
     * @param pattern 格式模式
     * @return 时间戳，解析失败返回null
     */
    public static Long stringToTimestampSafe(String dateStr, String pattern) {
        LocalDateTime dateTime = parseSafe(dateStr, pattern);
        return dateTime != null ? toTimestamp(dateTime) : null;
    }

    /**
     * 将默认格式的字符串解析为时间戳（解析失败返回null）
     * @param dateStr 日期时间字符串
     * @return 时间戳，解析失败返回null
     */
    public static Long stringToTimestampSafe(String dateStr) {
        return stringToTimestampSafe(dateStr, DEFAULT_DATETIME_PATTERN);
    }

    // ==================== 获取当前时间 ====================

    /**
     * 获取当前LocalDateTime
     * @return 当前LocalDateTime对象
     */
    public static LocalDateTime now() {
        return LocalDateTime.now();
    }

    /**
     * 获取当前时间戳
     * @return 当前时间戳（毫秒）
     */
    public static long currentTimestamp() {
        return System.currentTimeMillis();
    }

    /**
     * 获取当前启动的时间戳
     * @return 当前时间戳（毫秒）
     */
    public static long systemTimestamp() {return System.nanoTime() / 1_000_000L;}

    /**
     * 获取当前时间的字符串表示（默认格式）
     * @return 当前时间字符串
     */
    public static String currentTimeString() {
        return format(now());
    }

    /**
     * 获取当前时间的字符串表示（指定格式）
     * @param pattern 格式模式
     * @return 当前时间字符串
     */
    public static String currentTimeString(String pattern) {
        return format(now(), pattern);
    }

    /**
     * 获取周一
     * @param dateTime
     * @return
     */
    public static LocalDateTime startOfWeek(LocalDateTime dateTime) {
        return dateTime.with(DayOfWeek.MONDAY).toLocalDate().atStartOfDay();
    }

    /**
     * 获取本月第一天
     * @param dateTime
     * @return
     */
    public static LocalDateTime startOfMonth(LocalDateTime dateTime) {
        return dateTime.with(TemporalAdjusters.firstDayOfMonth()).toLocalDate().atStartOfDay();
    }


    // ==================== 时间计算工具方法 ====================

    /**
     * 获取指定时间当天的开始时间（00:00:00）
     * @param dateTime LocalDateTime对象
     * @return 当天的开始时间
     */
    public static LocalDateTime startOfDay(LocalDateTime dateTime) {
        return dateTime.toLocalDate().atStartOfDay();
    }

    /**
     * 获取指定时间当天的结束时间（23:59:59.999999999）
     * @param dateTime LocalDateTime对象
     * @return 当天的结束时间
     */
    public static LocalDateTime endOfDay(LocalDateTime dateTime) {
        return dateTime.toLocalDate().atTime(LocalTime.MAX);
    }

    /**
     * 获取指定时间戳当天的开始时间戳
     * @param timestamp 时间戳
     * @return 当天开始时间戳
     */
    public static long startOfDay(long timestamp) {
        return toTimestamp(startOfDay(ofTimestamp(timestamp)));
    }

    /**
     * 获取指定时间戳当天的结束时间戳
     * @param timestamp 时间戳
     * @return 当天结束时间戳
     */
    public static long endOfDay(long timestamp) {
        return toTimestamp(endOfDay(ofTimestamp(timestamp)));
    }

    /**
     * 判断时间是否过期
     * @param expireTime
     * @return
     */
    public static boolean isExpired(LocalDateTime expireTime) {
        return expireTime != null && expireTime.isBefore(now());
    }

    // ==================== 时间比较工具方法 ====================

    /**
     * 判断两个LocalDateTime是否在同一天
     * @param dt1 第一个时间
     * @param dt2 第二个时间
     * @return 是否在同一天
     */
    public static boolean isSameDay(LocalDateTime dt1, LocalDateTime dt2) {
        return dt1.toLocalDate().equals(dt2.toLocalDate());
    }

    /**
     * 判断两个时间戳是否在同一天
     * @param timestamp1 第一个时间戳
     * @param timestamp2 第二个时间戳
     * @return 是否在同一天
     */
    public static boolean isSameDay(long timestamp1, long timestamp2) {
        return isSameDay(ofTimestamp(timestamp1), ofTimestamp(timestamp2));
    }

    /**
     * 判断是否为今天
     * @param dateTime LocalDateTime对象
     * @return 是否为今天
     */
    public static boolean isToday(LocalDateTime dateTime) {
        return dateTime.toLocalDate().equals(LocalDate.now());
    }

    /**
     * 判断时间戳是否为今天
     * @param timestamp 时间戳
     * @return 是否为今天
     */
    public static boolean isToday(long timestamp) {
        return isToday(ofTimestamp(timestamp));
    }

    // ==================== 日期部分提取 ====================

    /**
     * 从LocalDateTime提取日期部分
     * @param dateTime LocalDateTime对象
     * @return LocalDate对象
     */
    public static LocalDate toLocalDate(LocalDateTime dateTime) {
        return dateTime.toLocalDate();
    }

    /**
     * 从LocalDateTime提取时间部分
     * @param dateTime LocalDateTime对象
     * @return LocalTime对象
     */
    public static LocalTime toLocalTime(LocalDateTime dateTime) {
        return dateTime.toLocalTime();
    }

    /**
     * 从时间戳提取日期部分
     * @param timestamp 时间戳
     * @return LocalDate对象
     */
    public static LocalDate toLocalDate(long timestamp) {
        return ofTimestamp(timestamp).toLocalDate();
    }

    /**
     * 从时间戳提取时间部分
     * @param timestamp 时间戳
     * @return LocalTime对象
     */
    public static LocalTime toLocalTime(long timestamp) {
        return ofTimestamp(timestamp).toLocalTime();
    }


    // ==================== 时间戳差值转中文持续时间 ====================

    /**
     * 计算两个时间戳的差值，并格式化为中文持续时间（如：1天2小时3分钟4秒500毫秒）
     * <p>此方法为最简洁的调用方式，仅需两个时间戳。</p>
     *
     * @param startTimestamp 开始时间戳（毫秒）
     * @param endTimestamp   结束时间戳（毫秒）
     * @return 中文持续时间字符串，若结束早于开始则前缀"负"，差值为0时返回"0秒"
     */
    public static String formatChineseDuration(long startTimestamp, long endTimestamp) {
        return formatDurationToChinese(Duration.between(ofTimestamp(startTimestamp), ofTimestamp(endTimestamp)));
    }


    /**
     * 将毫秒差值直接格式化为中文持续时间（常用于已计算好的差值）
     *
     * @param durationMillis 持续毫秒数（可为负数）
     * @return 中文持续时间字符串
     */
    public static String formatChineseDuration(long durationMillis) {
        return formatDurationToChinese(Duration.ofMillis(durationMillis));
    }

    /**
     * 将 Duration 对象格式化为中文持续时间（内部核心方法）
     *
     * @param duration 持续时间（可为负数）
     * @return 中文格式字符串
     */
    private static String formatDurationToChinese(Duration duration) {
        if (duration == null) {
            return "";
        }

        boolean negative = duration.isNegative();
        if (negative) {
            duration = duration.negated(); // 取绝对值方便拆解
        }

        long totalSeconds = duration.getSeconds();
        long days = totalSeconds / 86_400;                   // 整天数
        long hours = (totalSeconds % 86_400) / 3_600;       // 不足一天的小时
        long minutes = (totalSeconds % 3_600) / 60;         // 不足一小时的分钟
        long seconds = totalSeconds % 60;                   // 不足一分钟的秒
        long millis = duration.getNano() / 1_000_000;       // 毫秒部分（纳秒转毫秒）

        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append("天");
        if (hours > 0) sb.append(hours).append("小时");
        if (minutes > 0) sb.append(minutes).append("分钟");
        if (seconds > 0) sb.append(seconds).append("秒");
        if (millis > 0) sb.append(millis).append("毫秒");

        // 如果所有部分均为0，显示"0秒"
        if (sb.isEmpty()) {
            sb.append("0秒");
        }

        return negative ? "负" + sb : sb.toString();
    }

}
