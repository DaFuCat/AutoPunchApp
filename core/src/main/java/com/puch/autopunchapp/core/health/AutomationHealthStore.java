package com.puch.autopunchapp.core.health;

import android.content.Context;
import android.content.SharedPreferences;

import com.puch.autopunchapp.core.util.LogSanitizer;

/**
 * 自动任务健康状态：最近执行结果、失败原因、触发来源及实际预约时间。
 *
 * <p>所有数据保存在应用私有目录，并排除在系统备份之外。状态写入使用同一把锁，
 * 避免后台任务线程与界面刷新交错造成部分字段不一致。</p>
 */
public final class AutomationHealthStore {

    public static final String PREFS_NAME = "automation_health";

    public static final String TASK_CHECKIN_MORNING = "checkin_morning";
    public static final String TASK_CHECKIN_EVENING = "checkin_evening";
    public static final String TASK_CHECKIN_MAKEUP = "checkin_makeup";
    public static final String TASK_TIEBA = "tieba";
    public static final String TASK_BILIBILI = "bilibili";
    public static final String TASK_HEYBOX = "heybox";

    public static final String[] ALL_TASKS = {
            TASK_CHECKIN_MORNING, TASK_CHECKIN_EVENING, TASK_CHECKIN_MAKEUP,
            TASK_TIEBA, TASK_BILIBILI, TASK_HEYBOX
    };

    public static final String SCHEDULE_CHECKIN_MORNING = "checkin:morning";
    public static final String SCHEDULE_CHECKIN_EVENING = "checkin:evening";
    public static final String SCHEDULE_CHECKIN_KEEP_ALIVE = "checkin:keepalive";
    public static final String SCHEDULE_TIEBA = "tieba";
    public static final String SCHEDULE_BILIBILI = "bilibili";
    public static final String SCHEDULE_HEYBOX = "heybox";
    public static final String SCHEDULE_MAKEUP_PREFIX = "checkin:makeup:";
    public static final String[] SCHEDULE_MAKEUP_KEYS = {
            SCHEDULE_MAKEUP_PREFIX + "19", SCHEDULE_MAKEUP_PREFIX + "20",
            SCHEDULE_MAKEUP_PREFIX + "21", SCHEDULE_MAKEUP_PREFIX + "22",
            SCHEDULE_MAKEUP_PREFIX + "23"
    };

    public static final String TRIGGER_AUTOMATIC = "automatic";
    public static final String TRIGGER_MANUAL = "manual";
    public static final String TRIGGER_TEST = "test";
    public static final String EXTRA_TEST_TRIGGER = "extra_health_test_trigger";

    private static final String RESULT_PREFIX = "result:";
    private static final String STATUS_SUFFIX = ":status";
    private static final String TIME_SUFFIX = ":time";
    private static final String SUMMARY_SUFFIX = ":summary";
    private static final String REASON_SUFFIX = ":reason";
    private static final String TRIGGER_SUFFIX = ":trigger";
    private static final String SCHEDULE_PREFIX = "schedule:";
    private static final String KEY_AUTOSTART_CONFIRMED_AT = "environment:autostart_confirmed_at";
    private static final String KEY_BOOT_STATUS = "environment:boot_status";
    private static final String KEY_BOOT_TIME = "environment:boot_time";
    private static final String KEY_BOOT_MESSAGE = "environment:boot_message";

    private static final Object LOCK = new Object();
    private static final long RUNNING_STALE_MILLIS = 15 * 60 * 1000L;
    private static final int MAX_SUMMARY_LENGTH = 240;
    private static final int MAX_REASON_LENGTH = 500;

    private AutomationHealthStore() {
    }

    public enum Status {
        UNKNOWN,
        RUNNING,
        SUCCESS,
        PARTIAL,
        SKIPPED,
        FAILED;

        public String asString() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        public static Status fromString(String value) {
            if (value == null) {
                return UNKNOWN;
            }
            for (Status status : values()) {
                if (status.asString().equals(value)) {
                    return status;
                }
            }
            return UNKNOWN;
        }
    }

    public static final class Snapshot {
        private final Status status;
        private final long lastRunAt;
        private final String summary;
        private final String failureReason;
        private final String triggerSource;

        private Snapshot(Status status, long lastRunAt, String summary,
                         String failureReason, String triggerSource) {
            this.status = status;
            this.lastRunAt = lastRunAt;
            this.summary = summary;
            this.failureReason = failureReason;
            this.triggerSource = triggerSource;
        }

        public Status getStatus() {
            return status;
        }

        public long getLastRunAt() {
            return lastRunAt;
        }

        public String getSummary() {
            return summary;
        }

        public String getFailureReason() {
            return failureReason;
        }

        public String getTriggerSource() {
            return triggerSource;
        }

        public boolean isRunning() {
            return status == Status.RUNNING;
        }
    }

    public static final class BootRecovery {
        private final Status status;
        private final long recordedAt;
        private final String message;

        private BootRecovery(Status status, long recordedAt, String message) {
            this.status = status;
            this.recordedAt = recordedAt;
            this.message = message;
        }

        public Status getStatus() {
            return status;
        }

        public long getRecordedAt() {
            return recordedAt;
        }

        public String getMessage() {
            return message;
        }
    }

    public static void recordStarted(Context context, String taskId, String triggerSource) {
        synchronized (LOCK) {
            prefs(context).edit()
                    .putString(resultKey(taskId, STATUS_SUFFIX), Status.RUNNING.asString())
                    .putLong(resultKey(taskId, TIME_SUFFIX), System.currentTimeMillis())
                    .putString(resultKey(taskId, SUMMARY_SUFFIX), "正在执行…")
                    .putString(resultKey(taskId, REASON_SUFFIX), "")
                    .putString(resultKey(taskId, TRIGGER_SUFFIX), normalizeTrigger(triggerSource))
                    .apply();
        }
    }

    public static void recordFinished(Context context, String taskId, TaskRunReport report,
                                      String triggerSource) {
        if (report == null) {
            report = TaskRunReport.failed("任务未返回结果");
        }
        synchronized (LOCK) {
            prefs(context).edit()
                    .putString(resultKey(taskId, STATUS_SUFFIX), report.getStatus().asString())
                    .putLong(resultKey(taskId, TIME_SUFFIX), System.currentTimeMillis())
                    .putString(resultKey(taskId, SUMMARY_SUFFIX),
                            clean(report.getSummary(), MAX_SUMMARY_LENGTH))
                    .putString(resultKey(taskId, REASON_SUFFIX),
                            clean(report.getFailureReason(), MAX_REASON_LENGTH))
                    .putString(resultKey(taskId, TRIGGER_SUFFIX), normalizeTrigger(triggerSource))
                    .apply();
        }
    }

    public static Snapshot getSnapshot(Context context, String taskId) {
        SharedPreferences preferences = prefs(context);
        synchronized (LOCK) {
            Status status = Status.fromString(preferences.getString(
                    resultKey(taskId, STATUS_SUFFIX), null));
            long time = preferences.getLong(resultKey(taskId, TIME_SUFFIX), 0L);
            String summary = preferences.getString(resultKey(taskId, SUMMARY_SUFFIX), "");
            String reason = preferences.getString(resultKey(taskId, REASON_SUFFIX), "");
            String trigger = preferences.getString(resultKey(taskId, TRIGGER_SUFFIX), "");
            if (status == Status.RUNNING && time > 0
                    && System.currentTimeMillis() - time > RUNNING_STALE_MILLIS) {
                return new Snapshot(Status.FAILED, time, "上次运行未完成",
                        "任务可能被系统中断，请检查后台限制后重新测试", trigger);
            }
            return new Snapshot(status, time, summary, reason, trigger);
        }
    }

    public static void recordScheduled(Context context, String scheduleKey, long triggerAtMillis) {
        synchronized (LOCK) {
            prefs(context).edit().putLong(SCHEDULE_PREFIX + scheduleKey, triggerAtMillis).apply();
        }
    }

    public static void clearScheduled(Context context, String scheduleKey) {
        synchronized (LOCK) {
            prefs(context).edit().remove(SCHEDULE_PREFIX + scheduleKey).apply();
        }
    }

    public static long getScheduled(Context context, String scheduleKey) {
        synchronized (LOCK) {
            return prefs(context).getLong(SCHEDULE_PREFIX + scheduleKey, 0L);
        }
    }

    public static void markAutoStartConfirmed(Context context) {
        synchronized (LOCK) {
            prefs(context).edit()
                    .putLong(KEY_AUTOSTART_CONFIRMED_AT, System.currentTimeMillis())
                    .apply();
        }
    }

    public static long getAutoStartConfirmedAt(Context context) {
        synchronized (LOCK) {
            return prefs(context).getLong(KEY_AUTOSTART_CONFIRMED_AT, 0L);
        }
    }

    public static void recordBootRecovery(Context context, Status status, String message) {
        synchronized (LOCK) {
            prefs(context).edit()
                    .putString(KEY_BOOT_STATUS, status.asString())
                    .putLong(KEY_BOOT_TIME, System.currentTimeMillis())
                    .putString(KEY_BOOT_MESSAGE, clean(message, MAX_SUMMARY_LENGTH))
                    .apply();
        }
    }

    public static BootRecovery getLastBootRecovery(Context context) {
        synchronized (LOCK) {
            SharedPreferences preferences = prefs(context);
            return new BootRecovery(
                    Status.fromString(preferences.getString(KEY_BOOT_STATUS, null)),
                    preferences.getLong(KEY_BOOT_TIME, 0L),
                    preferences.getString(KEY_BOOT_MESSAGE, ""));
        }
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    private static String resultKey(String taskId, String suffix) {
        return RESULT_PREFIX + taskId + suffix;
    }

    private static String normalizeTrigger(String triggerSource) {
        if (TRIGGER_TEST.equals(triggerSource)) {
            return TRIGGER_TEST;
        }
        if (TRIGGER_AUTOMATIC.equals(triggerSource)) {
            return TRIGGER_AUTOMATIC;
        }
        return TRIGGER_MANUAL;
    }

    private static String clean(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        String sanitized = LogSanitizer.sanitize(value).replace('\n', ' ').replace('\r', ' ').trim();
        if (sanitized.length() > maxLength) {
            return sanitized.substring(0, maxLength - 1) + "…";
        }
        return sanitized;
    }
}
