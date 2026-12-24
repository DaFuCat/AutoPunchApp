package com.puch.autopunchapp.core.util;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;
import java.util.Random;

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

    public static void scheduleCheckInAlarms(Context context) {
        AppSettings s = new AppSettings(context);
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Random random = new Random();

        if (s.isEnableMorning()) {
            int morningMinute = random.nextInt(30);
            Calendar morningCal = Calendar.getInstance();
            morningCal.set(Calendar.HOUR_OF_DAY, 8);
            morningCal.set(Calendar.MINUTE, morningMinute);
            morningCal.set(Calendar.SECOND, random.nextInt(60));
            if (morningCal.getTimeInMillis() < System.currentTimeMillis()) {
                morningCal.add(Calendar.DAY_OF_YEAR, 1);
            }
            scheduleAlarm(context, alarmManager, CHECKIN_RECEIVER, ACTION_MORNING,
                    morningCal.getTimeInMillis(), 0);
            AppLogger.log("今日上班打卡将在 " + formatDelay(morningCal.getTimeInMillis() - System.currentTimeMillis()) + "后执行，打卡时间：" + morningCal.get(Calendar.HOUR_OF_DAY) + "点" + morningCal.get(Calendar.MINUTE) + "分" + morningCal.get(Calendar.SECOND) + "秒");
        }

        if (s.isEnableEvening()) {
            int eveningMinute = random.nextInt(6);
            Calendar eveningCal = Calendar.getInstance();
            eveningCal.set(Calendar.HOUR_OF_DAY, 18);
            eveningCal.set(Calendar.MINUTE, eveningMinute);
            eveningCal.set(Calendar.SECOND, random.nextInt(60));
            if (eveningCal.getTimeInMillis() < System.currentTimeMillis()) {
                eveningCal.add(Calendar.DAY_OF_YEAR, 1);
            }
            scheduleAlarm(context, alarmManager, CHECKIN_RECEIVER, ACTION_EVENING,
                    eveningCal.getTimeInMillis(), 1);
            AppLogger.log("今日下班打卡将在 " + formatDelay(eveningCal.getTimeInMillis() - System.currentTimeMillis()) + "后执行，打卡时间：" + eveningCal.get(Calendar.HOUR_OF_DAY) + "点" + eveningCal.get(Calendar.MINUTE) + "分" + eveningCal.get(Calendar.SECOND) + "秒");
        }

        int[] makeupHours = {19, 20, 21, 22, 23};
        for (int i = 0; i < makeupHours.length; i++) {
            Calendar makeupCal = Calendar.getInstance();
            makeupCal.set(Calendar.HOUR_OF_DAY, makeupHours[i]);
            makeupCal.set(Calendar.MINUTE, 0);
            makeupCal.set(Calendar.SECOND, 0);
            if (makeupCal.getTimeInMillis() < System.currentTimeMillis()) {
                makeupCal.add(Calendar.DAY_OF_YEAR, 1);
            }
            Intent intent = createReceiverIntent(context, CHECKIN_RECEIVER, ACTION_MAKEUP);
            intent.putExtra(EXTRA_HOUR, makeupHours[i]);
            PendingIntent pi = PendingIntent.getBroadcast(context, 100 + i, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            setExactAlarm(alarmManager, makeupCal.getTimeInMillis(), pi);
        }

        Calendar keepAliveCal = Calendar.getInstance();
        keepAliveCal.add(Calendar.MINUTE, 20);
        scheduleAlarm(context, alarmManager, CHECKIN_RECEIVER, ACTION_KEEP_ALIVE,
                keepAliveCal.getTimeInMillis(), 2);
    }

    public static void scheduleTiebaAlarm(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Random random = new Random();

        int tiebaMinute = random.nextInt(60);
        int tiebaSecond = random.nextInt(60);
        Calendar tiebaCal = Calendar.getInstance();
        tiebaCal.set(Calendar.HOUR_OF_DAY, 7);
        tiebaCal.set(Calendar.MINUTE, tiebaMinute);
        tiebaCal.set(Calendar.SECOND, tiebaSecond);
        if (tiebaCal.getTimeInMillis() < System.currentTimeMillis()) {
            tiebaCal.add(Calendar.DAY_OF_YEAR, 1);
        }
        scheduleAlarm(context, alarmManager, TIEBA_RECEIVER, ACTION_TIEBA_SIGN,
                tiebaCal.getTimeInMillis(), 3);
        AppLogger.log("今日贴吧自动签到将在 " + formatDelay(tiebaCal.getTimeInMillis() - System.currentTimeMillis()) + "后执行，签到时间：" + tiebaCal.get(Calendar.HOUR_OF_DAY) + "点" + tiebaCal.get(Calendar.MINUTE) + "分" + tiebaCal.get(Calendar.SECOND) + "秒");
    }

    private static void scheduleAlarm(Context context, AlarmManager alarmManager,
                                       String receiverClass, String action, long triggerTime, int requestCode) {
        Intent intent = createReceiverIntent(context, receiverClass, action);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        setExactAlarm(alarmManager, triggerTime, pendingIntent);
    }

    private static Intent createReceiverIntent(Context context, String receiverClass, String action) {
        Intent intent = new Intent();
        intent.setAction(action);
        intent.setClassName(context.getPackageName(), receiverClass);
        return intent;
    }

    private static void setExactAlarm(AlarmManager alarmManager, long triggerTime, PendingIntent pendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (!alarmManager.canScheduleExactAlarms()) {
                    AppLogger.log(TAG + ": 缺少 SCHEDULE_EXACT_ALARM 权限，跳过设置精确闹钟");
                    return;
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            }
        } catch (SecurityException e) {
            AppLogger.log(TAG + ": 设置闹钟权限被拒绝: " + e.getMessage());
        }
    }

    private static String formatDelay(long millis) {
        if (millis <= 0) return "";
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
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Random random = new Random();

        int bilibiliMinute = random.nextInt(60);
        int bilibiliSecond = random.nextInt(60);
        Calendar bilibiliCal = Calendar.getInstance();
        bilibiliCal.set(Calendar.HOUR_OF_DAY, 8);
        bilibiliCal.set(Calendar.MINUTE, bilibiliMinute);
        bilibiliCal.set(Calendar.SECOND, bilibiliSecond);
        if (bilibiliCal.getTimeInMillis() < System.currentTimeMillis()) {
            bilibiliCal.add(Calendar.DAY_OF_YEAR, 1);
        }
        scheduleAlarm(context, alarmManager, BILIBILI_RECEIVER, ACTION_BILIBILI_SIGN,
                bilibiliCal.getTimeInMillis(), 4);
        AppLogger.log("今日B站助手将在 " + formatDelay(bilibiliCal.getTimeInMillis() - System.currentTimeMillis()) + "后执行，执行时间：" + bilibiliCal.get(Calendar.HOUR_OF_DAY) + "点" + bilibiliCal.get(Calendar.MINUTE) + "分" + bilibiliCal.get(Calendar.SECOND) + "秒");
    }

    public static void cancelBilibiliAlarm(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = createReceiverIntent(context, BILIBILI_RECEIVER, ACTION_BILIBILI_SIGN);
        PendingIntent pi = PendingIntent.getBroadcast(context, 4, intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pi != null) {
            alarmManager.cancel(pi);
            pi.cancel();
        }
    }

    public static void scheduleHeyboxAlarm(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Random random = new Random();

        int heyboxMinute = random.nextInt(60);
        int heyboxSecond = random.nextInt(60);
        Calendar heyboxCal = Calendar.getInstance();
        heyboxCal.set(Calendar.HOUR_OF_DAY, 8);
        heyboxCal.set(Calendar.MINUTE, heyboxMinute);
        heyboxCal.set(Calendar.SECOND, heyboxSecond);
        if (heyboxCal.getTimeInMillis() < System.currentTimeMillis()) {
            heyboxCal.add(Calendar.DAY_OF_YEAR, 1);
        }
        scheduleAlarm(context, alarmManager, HEYBOX_RECEIVER, ACTION_HEYBOX_SIGN,
                heyboxCal.getTimeInMillis(), 5);
        AppLogger.log("今日小黑盒自动签到将在 " + formatDelay(heyboxCal.getTimeInMillis() - System.currentTimeMillis()) + "后执行，执行时间：" + heyboxCal.get(Calendar.HOUR_OF_DAY) + "点" + heyboxCal.get(Calendar.MINUTE) + "分" + heyboxCal.get(Calendar.SECOND) + "秒");
    }

    public static void cancelHeyboxAlarm(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = createReceiverIntent(context, HEYBOX_RECEIVER, ACTION_HEYBOX_SIGN);
        PendingIntent pi = PendingIntent.getBroadcast(context, 5, intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pi != null) {
            alarmManager.cancel(pi);
            pi.cancel();
        }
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

        String[] actions = {
                ACTION_MORNING,
                ACTION_EVENING,
                ACTION_KEEP_ALIVE
        };
        for (int i = 0; i < actions.length; i++) {
            Intent intent = createReceiverIntent(context, CHECKIN_RECEIVER, actions[i]);
            PendingIntent pi = PendingIntent.getBroadcast(context, i, intent,
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
            if (pi != null) {
                alarmManager.cancel(pi);
                pi.cancel();
            }
        }

        for (int i = 0; i < 5; i++) {
            Intent intent = createReceiverIntent(context, CHECKIN_RECEIVER, ACTION_MAKEUP);
            PendingIntent pi = PendingIntent.getBroadcast(context, 100 + i, intent,
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
            if (pi != null) {
                alarmManager.cancel(pi);
                pi.cancel();
            }
        }
    }

    public static void cancelTiebaAlarm(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = createReceiverIntent(context, TIEBA_RECEIVER, ACTION_TIEBA_SIGN);
        PendingIntent pi = PendingIntent.getBroadcast(context, 3, intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pi != null) {
            alarmManager.cancel(pi);
            pi.cancel();
        }
    }
}
