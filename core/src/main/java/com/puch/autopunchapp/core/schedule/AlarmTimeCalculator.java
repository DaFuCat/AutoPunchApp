package com.puch.autopunchapp.core.schedule;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Objects;
import java.util.Random;

/**
 * 计算周期任务的触发时间。
 *
 * <p>每日任务在指定时间窗口内使用“按日期固定”的随机偏移：同一天重复计算的结果一致，
 * 因此应用回到前台或系统重启后重新注册闹钟不会改变当天计划，也不会在同一天重复触发。
 * 只有严格晚于当前时间的计划才会被返回，触发后再次计算自然落到下一天。</p>
 */
public final class AlarmTimeCalculator {

    private AlarmTimeCalculator() {
    }

    /**
     * 计算严格晚于 {@code nowMillis} 的下一次每日触发时间。
     *
     * @param nowMillis     当前时间（毫秒时间戳）
     * @param startHour     时间窗口的起始小时（0-23）
     * @param windowSeconds 时间窗口长度（秒）；传 1 表示固定在该小时整点触发
     * @param salt          任务标识，用于让不同任务的随机偏移互相独立
     * @param zone          计算使用的时区
     * @return 下一次触发时间（毫秒时间戳）
     */
    public static long nextDailyTrigger(long nowMillis, int startHour, int windowSeconds,
                                        int salt, ZoneId zone) {
        Objects.requireNonNull(zone, "zone");
        if (startHour < 0 || startHour > 23) {
            throw new IllegalArgumentException("startHour must be between 0 and 23: " + startHour);
        }
        if (windowSeconds < 1 || windowSeconds > 24 * 60 * 60) {
            throw new IllegalArgumentException("windowSeconds must be between 1 and 86400: " + windowSeconds);
        }

        LocalDate date = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate();
        // 当天的计划已过时，下一天的同一时间窗口必然晚于当前时间。
        for (int attempt = 0; attempt < 2; attempt++) {
            int offsetSeconds = offsetSeconds(date, windowSeconds, salt);
            LocalDateTime localTime = date.atStartOfDay()
                    .plusHours(startHour)
                    .plusSeconds(offsetSeconds);
            long triggerMillis = localTime.atZone(zone).toInstant().toEpochMilli();
            if (triggerMillis > nowMillis) {
                return triggerMillis;
            }
            date = date.plusDays(1);
        }
        throw new IllegalStateException("Unable to calculate the next daily trigger time");
    }

    static int offsetSeconds(LocalDate date, int windowSeconds, int salt) {
        long seed = date.toEpochDay() * 0x9E3779B97F4A7C15L + salt;
        return new Random(seed).nextInt(windowSeconds);
    }

    /**
     * 计算固定间隔的下一次触发时间，并对齐到时间轴上的间隔整数倍。
     *
     * <p>例如间隔为 20 分钟时，触发点固定为 00:00、00:20、00:40……。这样重复调用不会把
     * 下一次触发不断向后顺延，也让保活任务的续期日志可以按触发时间稳定去重。</p>
     *
     * @param nowMillis      当前时间（毫秒时间戳）
     * @param intervalMillis 间隔毫秒数，必须大于 0
     * @return 严格晚于当前时间的下一个间隔边界
     */
    public static long nextIntervalTrigger(long nowMillis, long intervalMillis) {
        if (intervalMillis <= 0) {
            throw new IllegalArgumentException("intervalMillis must be greater than 0: " + intervalMillis);
        }
        long remainder = Math.floorMod(nowMillis, intervalMillis);
        return nowMillis - remainder + intervalMillis;
    }
}
