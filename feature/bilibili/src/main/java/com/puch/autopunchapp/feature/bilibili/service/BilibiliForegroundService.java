package com.puch.autopunchapp.feature.bilibili.service;

import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.core.util.NotificationHelper;
import com.puch.autopunchapp.core.health.AutomationHealthStore;
import com.puch.autopunchapp.feature.bilibili.task.BilibiliSignTask;

import android.app.Notification;
import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

public class BilibiliForegroundService extends Service {
    private static final String TAG = "BilibiliForegroundService";
    private static final String CHANNEL_ID = "autopunch_bilibili_channel";
    private static final int NOTIFICATION_ID = 3;

    public static final String ACTION_BILIBILI_SIGN = "com.puch.autopunchapp.ACTION_BILIBILI_SIGN";

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationHelper.createChannel(this, CHANNEL_ID,
                "B站助手服务", "保持B站助手服务在后台运行");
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
                this, CHANNEL_ID, "B站助手运行中", "正在执行: " + action);
        startForeground(NOTIFICATION_ID, notification);

        new Thread(() -> {
            try {
                if (ACTION_BILIBILI_SIGN.equals(action)) {
                    AppSettings settings = new AppSettings(this);
                    String trigger = intent.getBooleanExtra(AutomationHealthStore.EXTRA_TEST_TRIGGER, false)
                            ? AutomationHealthStore.TRIGGER_TEST
                            : AutomationHealthStore.TRIGGER_AUTOMATIC;
                    new BilibiliSignTask(settings).setHealthTriggerSource(trigger).execute();
                } else {
                    AppLogger.log("未知 action: " + action);
                }
            } catch (Exception e) {
                AppLogger.log("执行B站助手任务异常: " + e.getMessage());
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
