package com.puch.autopunchapp.feature.checkin.util;

import com.puch.autopunchapp.feature.checkin.config.CheckinConfig;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 晚间补卡判定规则。
 *
 * <p>补卡只在以下条件同时满足时执行：下班打卡已开启、当天是工作日、本地没有今日已完成记录，
 * 并且考勤接口查询成功且今日确实没有下班打卡记录。任何无法确认的情况都选择跳过，避免重复打卡。</p>
 */
public final class MakeUpPolicy {

    public enum Decision {
        NEEDS_QUERY,
        EXECUTE,
        SKIP_DISABLED,
        SKIP_WEEKEND,
        SKIP_LOCAL_SUCCESS,
        SKIP_ALREADY_CHECKED_IN,
        SKIP_QUERY_FAILED
    }

    private MakeUpPolicy() {
    }

    /**
     * 查询考勤记录之前的本地判定。
     */
    public static Decision precheck(DayOfWeek dayOfWeek, boolean eveningCheckInEnabled,
                                    boolean alreadyCompletedToday) {
        Objects.requireNonNull(dayOfWeek, "dayOfWeek");
        if (!eveningCheckInEnabled) {
            return Decision.SKIP_DISABLED;
        }
        if (dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY) {
            return Decision.SKIP_WEEKEND;
        }
        if (alreadyCompletedToday) {
            return Decision.SKIP_LOCAL_SUCCESS;
        }
        return Decision.NEEDS_QUERY;
    }

    /**
     * 考勤记录查询之后的判定。
     *
     * @param hasEveningCheckIn true 已有下班记录；false 查询成功但没有记录；null 查询失败、状态未知
     */
    public static Decision afterQuery(Boolean hasEveningCheckIn) {
        if (hasEveningCheckIn == null) {
            return Decision.SKIP_QUERY_FAILED;
        }
        return hasEveningCheckIn ? Decision.SKIP_ALREADY_CHECKED_IN : Decision.EXECUTE;
    }

    /**
     * 中午 12 点及之后的打卡视为下班打卡，与页面手动打卡的上午/下午划分保持一致。
     */
    public static boolean isEveningPunch(LocalDateTime punchTime, LocalDate today) {
        Objects.requireNonNull(punchTime, "punchTime");
        Objects.requireNonNull(today, "today");
        return punchTime.toLocalDate().equals(today)
                && punchTime.getHour() >= CheckinConfig.EVENING_RECORD_START_HOUR;
    }
}
