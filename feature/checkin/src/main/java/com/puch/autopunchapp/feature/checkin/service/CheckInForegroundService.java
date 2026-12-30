package com.puch.autopunchapp.feature.checkin.service;

import com.puch.autopunchapp.feature.checkin.task.CheckInTask;
import com.puch.autopunchapp.core.health.AutomationHealthStore;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.NotificationHelper;

import android.app.Notification;
import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

public class CheckInForegroundService extends Service {
    private static final String TAG = "CheckInForegroundService";
    private static final String CHANNEL_ID = "autopunch_checkin_channel";
    private static final int NOTIFICATION_ID = 1;

    public static final String ACTION_MORNING = "com.puch.autopunchapp.ACTION_MORNING";
    public static final String ACTION_EVENING = "com.puch.autopunchapp.ACTION_EVENING";
    public static final String ACTION_KEEP_ALIVE = "com.puch.autopunchapp.ACTION_KEEP_ALIVE";
    public static final String ACTION_MAKEUP = "com.puch.autopunchapp.ACTION_MAKEUP";
    public static final String EXTRA_HOUR = "extra_hour";

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationHelper.createChannel(this, CHANNEL_ID,
                "自动打卡服务", "保持自动打卡服务在后台运行");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            stopSelf(startId);
            return START_NOT_STICKY;
        }

        String action = intent.getAction();
        AppLogger.log("收到 action: " + action);

        Notification notification = NotificationHelper.buildForegroundNotification(
                this, CHANNEL_ID, "自动打卡运行中", "正在执行: " + action);
        startForeground(NOTIFICATION_ID, notification);

        new Thread(() -> {
            try {
                String trigger = intent.getBooleanExtra(AutomationHealthStore.EXTRA_TEST_TRIGGER, false)
                        ? AutomationHealthStore.TRIGGER_TEST
                        : AutomationHealthStore.TRIGGER_AUTOMATIC;
                switch (action) {
                    case ACTION_MORNING:
                        new CheckInTask(this, CheckInTask.CheckInType.MORNING)
                                .setHealthTriggerSource(trigger).execute();
                        break;
                    case ACTION_EVENING:
                        new CheckInTask(this, CheckInTask.CheckInType.EVENING)
                                .setHealthTriggerSource(trigger).execute();
                        break;
                    case ACTION_KEEP_ALIVE:
                        new CheckInTask(this, CheckInTask.CheckInType.KEEP_ALIVE).execute();
                        break;
                    case ACTION_MAKEUP:
                        int hour = intent.getIntExtra(EXTRA_HOUR, 19);
                        new CheckInTask(this, CheckInTask.CheckInType.MAKEUP, hour)
                                .setHealthTriggerSource(trigger).execute();
                        break;
                    default:
                        AppLogger.log("未知 action: " + action);
                }
            } catch (Exception e) {
                AppLogger.log("执行打卡任务异常: " + e.getMessage());
            } finally {
                stopSelf(startId);
            }
        }).start();

        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }


}
