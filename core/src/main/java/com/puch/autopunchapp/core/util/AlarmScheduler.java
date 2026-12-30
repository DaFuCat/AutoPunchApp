package com.puch.autopunchapp.core.util;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.puch.autopunchapp.core.permission.TaskPermissionHelper;
import com.puch.autopunchapp.core.health.AutomationHealthStore;
import com.puch.autopunchapp.core.schedule.AlarmTimeCalculator;
import com.puch.autopunchapp.core.schedule.ScheduleLogDeduplicator;

import java.text.SimpleDateFormat;
import java.time.ZoneId;
import java.util.Date;
import java.util.Locale;

/**
 * 自动任务调度中心。
 *
 * <p>每日任务使用按日期固定的时间窗口：同一天重复注册不会改变计划，任务触发后再次注册
 * 会自然落到下一次（通常是下一天），从而形成每天自动续期的闭环。</p>
 */
public class AlarmScheduler {

    private static final String TAG = "AlarmScheduler";
    private static final String CHECKIN_RECEIVER = "com.puch.autopunchapp.feature.checkin.receiver.CheckInAlarmReceiver";
    private static final String TIEBA_RECEIVER = "com.puch.autopunchapp.feature.tieba.receiver.TiebaAlarmReceiver";
    private static final String BILIBILI_RECEIVER = "com.puch.autopunchapp.feature.bilibili.receiver.BilibiliAlarmReceiver";
    private static final String HEYBOX_RECEIVER = "com.puch.autopunchapp.feature.heybox.receiver.HeyboxAlarmReceiver";

    public static final String ACTION_MORNING = "com.puch.autopunchapp.ALARM_MORNING";
    public static final String ACTION_EVENING = "com.puch.autopunchapp.ALARM_EVENING";
    public static final String ACTION_KEEP_ALIVE = "com.puch.autopunchapp.ALARM_KEEP_ALIVE";
    public static final String ACTION_MAKEUP = "com.puch.autopunchapp.ALARM_MAKEUP";
    public static final String ACTION_SIMULATE = "com.puch.autopunchapp.ALARM_SIMULATE";
    public static final String ACTION_TIEBA_SIGN = "com.puch.autopunchapp.ALARM_TIEBA_SIGN";
    public static final String ACTION_BILIBILI_SIGN = "com.puch.autopunchapp.ALARM_BILIBILI_SIGN";
    public static final String ACTION_HEYBOX_SIGN = "com.puch.autopunchapp.ALARM_HEYBOX_SIGN";
    public static final String EXTRA_HOUR = "extra_hour";

    private static final int REQUEST_MORNING = 0;
    private static final int REQUEST_EVENING = 1;
    private static final int REQUEST_KEEP_ALIVE = 2;
    private static final int REQUEST_TIEBA = 3;
    private static final int REQUEST_BILIBILI = 4;
    private static final int REQUEST_HEYBOX = 5;
    private static final int REQUEST_MAKEUP_BASE = 100;

    private static final int[] MAKEUP_HOURS = {19, 20, 21, 22, 23};
    private static final int MORNING_START_HOUR = 8;
    private static final int MORNING_WINDOW_SECONDS = 30 * 60;
    private static final int EVENING_START_HOUR = 18;
    private static final int EVENING_WINDOW_SECONDS = 6 * 60;
    private static final int TIEBA_START_HOUR = 7;
    private static final int BILIBILI_START_HOUR = 8;
    private static final int HEYBOX_START_HOUR = 8;
    private static final int HOUR_WINDOW_SECONDS = 60 * 60;
    private static final int KEEP_ALIVE_INTERVAL_MILLIS = 20 * 60 * 1000;

    // 各任务的随机种子前缀，保证不同任务的每日偏移互相独立。
    private static final int SALT_MORNING = 1101;
    private static final int SALT_EVENING = 1102;
    private static final int SALT_MAKEUP = 1200;
    private static final int SALT_TIEBA = 2101;
    private static final int SALT_BILIBILI = 3101;
    private static final int SALT_HEYBOX = 4101;

    private static final ScheduleLogDeduplicator LOG_DEDUPER = new ScheduleLogDeduplicator();
    private static final String LOG_KEY_MISSING_PERMISSION = "permission:missing";
    private static boolean permissionReportedMissing = false;

    /**
     * 重新预约所有已开启的自动任务。重复调用是幂等的：
     * 每日任务当天的时间不会改变，已经触发过的任务会排到下一天。
     */
    public static void rescheduleEnabledTasks(Context context) {
        AppSettings settings = new AppSettings(context);
        if (!hasEnabledAutoTasks(settings)) {
            cancelAllAlarms(context);
            return;
        }
        if (!ensureExactAlarmPermission(context)) {
            return;
        }

        if (settings.isEnableCheckInModule() && settings.isEnableService()) {
            scheduleCheckInAlarms(context);
        } else {
            cancelCheckInAlarms(context);
        }

        if (settings.isEnableTiebaModule() && settings.isTiebaAutoTaskEnabled()) {
            scheduleTiebaAlarm(context);
        } else {
            cancelTiebaAlarm(context);
        }

        if (settings.isEnableBilibiliModule() && settings.isEnableBilibiliAuto()) {
            scheduleBilibiliAlarm(context);
        } else {
            cancelBilibiliAlarm(context);
        }

        if (settings.isEnableHeyboxModule() && settings.isEnableHeyboxAuto()) {
            scheduleHeyboxAlarm(context);
        } else {
            cancelHeyboxAlarm(context);
        }
    }

    /**
     * 当前是否有任意一个模块开启了自动任务（与是否已授权无关）。
     */
    public static boolean hasEnabledAutoTasks(Context context) {
        return hasEnabledAutoTasks(new AppSettings(context));
    }

    private static boolean hasEnabledAutoTasks(AppSettings settings) {
        return (settings.isEnableCheckInModule() && settings.isEnableService())
                || (settings.isEnableTiebaModule() && settings.isTiebaAutoTaskEnabled())
                || (settings.isEnableBilibiliModule() && settings.isEnableBilibiliAuto())
                || (settings.isEnableHeyboxModule() && settings.isEnableHeyboxAuto());
    }

    public static void scheduleCheckInAlarms(Context context) {
        AppSettings settings = new AppSettings(context);
        if (!settings.isEnableCheckInModule() || !settings.isEnableService()) {
            cancelCheckInAlarms(context);
            return;
        }
        if (!ensureExactAlarmPermission(context)) {
            return;
        }

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        long now = System.currentTimeMillis();
        ZoneId zone = ZoneId.systemDefault();

        if (settings.isEnableMorning()) {
            scheduleDailyAlarm(context, alarmManager, CHECKIN_RECEIVER, ACTION_MORNING,
                    REQUEST_MORNING, now, MORNING_START_HOUR, MORNING_WINDOW_SECONDS, SALT_MORNING,
                    zone, AutomationHealthStore.SCHEDULE_CHECKIN_MORNING, "上班打卡");
        } else {
            cancelAlarm(context, alarmManager, CHECKIN_RECEIVER, ACTION_MORNING, REQUEST_MORNING,
                    AutomationHealthStore.SCHEDULE_CHECKIN_MORNING);
            LOG_DEDUPER.forget(AutomationHealthStore.SCHEDULE_CHECKIN_MORNING);
        }

        if (settings.isEnableEvening()) {
            scheduleDailyAlarm(context, alarmManager, CHECKIN_RECEIVER, ACTION_EVENING,
                    REQUEST_EVENING, now, EVENING_START_HOUR, EVENING_WINDOW_SECONDS, SALT_EVENING,
                    zone, AutomationHealthStore.SCHEDULE_CHECKIN_EVENING, "下班打卡");
        } else {
            cancelAlarm(context, alarmManager, CHECKIN_RECEIVER, ACTION_EVENING, REQUEST_EVENING,
                    AutomationHealthStore.SCHEDULE_CHECKIN_EVENING);
            LOG_DEDUPER.forget(AutomationHealthStore.SCHEDULE_CHECKIN_EVENING);
        }

        if (settings.isEnableEvening()) {
            for (int i = 0; i < MAKEUP_HOURS.length; i++) {
                int hour = MAKEUP_HOURS[i];
                long trigger = AlarmTimeCalculator.nextDailyTrigger(now, hour, 1,
                        SALT_MAKEUP + hour, zone);
                scheduleAlarm(context, alarmManager, CHECKIN_RECEIVER, ACTION_MAKEUP,
                        trigger, REQUEST_MAKEUP_BASE + i, hour,
                        AutomationHealthStore.SCHEDULE_MAKEUP_PREFIX + hour, "下班补卡(" + hour + "点)");
            }
        } else {
            // 关闭下班打卡时同步取消补卡计划，避免仍然在晚间自动提交下班打卡。
            for (int i = 0; i < MAKEUP_HOURS.length; i++) {
                cancelAlarm(context, alarmManager, CHECKIN_RECEIVER, ACTION_MAKEUP,
                        REQUEST_MAKEUP_BASE + i,
                        AutomationHealthStore.SCHEDULE_MAKEUP_PREFIX + MAKEUP_HOURS[i]);
            }
            LOG_DEDUPER.forgetByPrefix(AutomationHealthStore.SCHEDULE_MAKEUP_PREFIX);
        }

        long keepAliveTrigger = AlarmTimeCalculator.nextIntervalTrigger(now, KEEP_ALIVE_INTERVAL_MILLIS);
        scheduleAlarm(context, alarmManager, CHECKIN_RECEIVER, ACTION_KEEP_ALIVE,
                keepAliveTrigger, REQUEST_KEEP_ALIVE, null,
                AutomationHealthStore.SCHEDULE_CHECKIN_KEEP_ALIVE, "打卡保活");
    }

    public static void scheduleTiebaAlarm(Context context) {
        AppSettings settings = new AppSettings(context);
        if (!settings.isEnableTiebaModule() || !settings.isTiebaAutoTaskEnabled()) {
            cancelTiebaAlarm(context);
            return;
        }
        if (!ensureExactAlarmPermission(context)) {
            return;
        }
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        scheduleDailyAlarm(context, alarmManager, TIEBA_RECEIVER, ACTION_TIEBA_SIGN,
                REQUEST_TIEBA, System.currentTimeMillis(), TIEBA_START_HOUR, HOUR_WINDOW_SECONDS,
                SALT_TIEBA, ZoneId.systemDefault(), AutomationHealthStore.SCHEDULE_TIEBA, "贴吧自动签到");
    }

    private static void scheduleDailyAlarm(Context context, AlarmManager alarmManager,
                                           String receiverClass, String action, int requestCode,
                                           long now, int startHour, int windowSeconds, int salt,
                                           ZoneId zone, String logKey, String label) {
        long triggerTime = AlarmTimeCalculator.nextDailyTrigger(
                now, startHour, windowSeconds, salt, zone);
        scheduleAlarm(context, alarmManager, receiverClass, action, triggerTime,
                requestCode, null, logKey, label);
    }

    private static void scheduleAlarm(Context context, AlarmManager alarmManager,
                                      String receiverClass, String action, long triggerTime,
                                      int requestCode, Integer hour, String logKey, String label) {
        Intent intent = createReceiverIntent(context, receiverClass, action);
        if (hour != null) {
            intent.putExtra(EXTRA_HOUR, hour);
        }
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (setExactAlarm(alarmManager, triggerTime, pendingIntent)) {
            AutomationHealthStore.recordScheduled(context, logKey, triggerTime);
            if (LOG_DEDUPER.shouldLog(logKey, triggerTime)) {
                AppLogger.log("下次" + label + "将在 " + formatDelay(triggerTime - System.currentTimeMillis())
                        + "后执行，时间：" + formatTriggerTime(triggerTime));
            }
        } else {
            AutomationHealthStore.clearScheduled(context, logKey);
        }
    }

    /**
     * 权限状态纳入日志去重：持续缺失时只记录一次，恢复后清除去重状态以便重新记录下一次预约。
     */
    private static synchronized boolean ensureExactAlarmPermission(Context context) {
        if (TaskPermissionHelper.canScheduleExactAlarms(context)) {
            if (permissionReportedMissing) {
                permissionReportedMissing = false;
                LOG_DEDUPER.clear();
            }
            return true;
        }
        if (!permissionReportedMissing) {
            permissionReportedMissing = true;
            LOG_DEDUPER.clear();
        }
        if (LOG_DEDUPER.shouldLog(LOG_KEY_MISSING_PERMISSION, -1L)) {
            AppLogger.log(TAG + ": 缺少精确闹钟权限，自动任务暂时无法预约；请前往 设置-自动任务权限 授权");
        }
        return false;
    }

    private static void cancelAlarm(Context context, AlarmManager alarmManager,
                                    String receiverClass, String action, int requestCode,
                                    String scheduleKey) {
        Intent intent = createReceiverIntent(context, receiverClass, action);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, requestCode, intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent);
            pendingIntent.cancel();
        }
        AutomationHealthStore.clearScheduled(context, scheduleKey);
    }

    private static Intent createReceiverIntent(Context context, String receiverClass, String action) {
        Intent intent = new Intent();
        intent.setAction(action);
        intent.setClassName(context.getPackageName(), receiverClass);
        return intent;
    }

    private static boolean setExactAlarm(AlarmManager alarmManager, long triggerTime,
                                         PendingIntent pendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (!alarmManager.canScheduleExactAlarms()) {
                    AppLogger.log(TAG + ": 缺少 SCHEDULE_EXACT_ALARM 权限，跳过设置精确闹钟");
                    return false;
                }
            }
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            return true;
        } catch (SecurityException e) {
            AppLogger.log(TAG + ": 设置闹钟权限被拒绝: " + e.getMessage());
            return false;
        }
    }

    private static String formatTriggerTime(long triggerTime) {
        return new SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()).format(new Date(triggerTime));
    }

    private static String formatDelay(long millis) {
        if (millis <= 0) return "0秒";
        long hours = millis / 3600000;
        long minutes = (millis % 3600000) / 60000;
        long seconds = (millis % 60000) / 1000;
        StringBuilder sb = new StringBuilder();
        if (hours > 0) sb.append(hours).append("小时");
        if (minutes > 0) sb.append(minutes).append("分");
        if (seconds > 0 || sb.length() == 0) sb.append(seconds).append("秒");
        return sb.toString();
    }

    public static void scheduleBilibiliAlarm(Context context) {
        AppSettings settings = new AppSettings(context);
        if (!settings.isEnableBilibiliModule() || !settings.isEnableBilibiliAuto()) {
            cancelBilibiliAlarm(context);
            return;
        }
        if (!ensureExactAlarmPermission(context)) {
            return;
        }
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        scheduleDailyAlarm(context, alarmManager, BILIBILI_RECEIVER, ACTION_BILIBILI_SIGN,
                REQUEST_BILIBILI, System.currentTimeMillis(), BILIBILI_START_HOUR,
                HOUR_WINDOW_SECONDS, SALT_BILIBILI, ZoneId.systemDefault(),
                AutomationHealthStore.SCHEDULE_BILIBILI, "B站助手");
    }

    public static void cancelBilibiliAlarm(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;
        cancelAlarm(context, alarmManager, BILIBILI_RECEIVER, ACTION_BILIBILI_SIGN, REQUEST_BILIBILI,
                AutomationHealthStore.SCHEDULE_BILIBILI);
        LOG_DEDUPER.forgetByPrefix(AutomationHealthStore.SCHEDULE_BILIBILI);
    }

    public static void scheduleHeyboxAlarm(Context context) {
        AppSettings settings = new AppSettings(context);
        if (!settings.isEnableHeyboxModule() || !settings.isEnableHeyboxAuto()) {
            cancelHeyboxAlarm(context);
            return;
        }
        if (!ensureExactAlarmPermission(context)) {
            return;
        }
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        scheduleDailyAlarm(context, alarmManager, HEYBOX_RECEIVER, ACTION_HEYBOX_SIGN,
                REQUEST_HEYBOX, System.currentTimeMillis(), HEYBOX_START_HOUR,
                HOUR_WINDOW_SECONDS, SALT_HEYBOX, ZoneId.systemDefault(),
                AutomationHealthStore.SCHEDULE_HEYBOX, "小黑盒自动签到");
    }

    public static void cancelHeyboxAlarm(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;
        cancelAlarm(context, alarmManager, HEYBOX_RECEIVER, ACTION_HEYBOX_SIGN, REQUEST_HEYBOX,
                AutomationHealthStore.SCHEDULE_HEYBOX);
        LOG_DEDUPER.forgetByPrefix(AutomationHealthStore.SCHEDULE_HEYBOX);
    }

    public static void cancelAllAlarms(Context context) {
        cancelCheckInAlarms(context);
        cancelTiebaAlarm(context);
        cancelBilibiliAlarm(context);
        cancelHeyboxAlarm(context);
    }

    public static void cancelCheckInAlarms(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        cancelAlarm(context, alarmManager, CHECKIN_RECEIVER, ACTION_MORNING, REQUEST_MORNING,
                AutomationHealthStore.SCHEDULE_CHECKIN_MORNING);
        cancelAlarm(context, alarmManager, CHECKIN_RECEIVER, ACTION_EVENING, REQUEST_EVENING,
                AutomationHealthStore.SCHEDULE_CHECKIN_EVENING);
        cancelAlarm(context, alarmManager, CHECKIN_RECEIVER, ACTION_KEEP_ALIVE, REQUEST_KEEP_ALIVE,
                AutomationHealthStore.SCHEDULE_CHECKIN_KEEP_ALIVE);

        for (int i = 0; i < MAKEUP_HOURS.length; i++) {
            cancelAlarm(context, alarmManager, CHECKIN_RECEIVER, ACTION_MAKEUP,
                    REQUEST_MAKEUP_BASE + i,
                    AutomationHealthStore.SCHEDULE_MAKEUP_PREFIX + MAKEUP_HOURS[i]);
        }
        LOG_DEDUPER.forgetByPrefix("checkin");
    }

    public static void cancelTiebaAlarm(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;
        cancelAlarm(context, alarmManager, TIEBA_RECEIVER, ACTION_TIEBA_SIGN, REQUEST_TIEBA,
                AutomationHealthStore.SCHEDULE_TIEBA);
        LOG_DEDUPER.forgetByPrefix(AutomationHealthStore.SCHEDULE_TIEBA);
    }
}
