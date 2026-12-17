package com.puch.autopunchapp.feature.tieba.service;

import com.puch.autopunchapp.feature.tieba.R;
import com.puch.autopunchapp.feature.tieba.task.TiebaSignTask;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import androidx.core.app.NotificationCompat;

public class TiebaForegroundService extends Service {
    private static final String TAG = "TiebaForegroundService";
    private static final String CHANNEL_ID = "autopunch_tieba_channel";
    private static final int NOTIFICATION_ID = 2;

    public static final String ACTION_TIEBA_SIGN = "com.puch.autopunchapp.ACTION_TIEBA_SIGN";

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            stopSelf(startId);
            return START_NOT_STICKY;
        }

        String action = intent.getAction();
        AppLogger.log("收到 action: " + action);

        Notification notification = buildNotification(action);
        startForeground(NOTIFICATION_ID, notification);

        new Thread(() -> {
            try {
                if (ACTION_TIEBA_SIGN.equals(action)) {
                    AppSettings tiebaSettings = new AppSettings(this);
                    new TiebaSignTask(tiebaSettings).execute();
                } else {
                    AppLogger.log("未知 action: " + action);
                }
            } catch (Exception e) {
                AppLogger.log("执行贴吧签到任务异常: " + e.getMessage());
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

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "贴吧签到服务",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("保持贴吧签到服务在后台运行");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private Notification buildNotification(String action) {
        String title = "贴吧签到运行中";
        String content = "正在执行: " + action;

        Intent intent = new Intent();
        intent.setClassName(getPackageName(), "com.puch.autopunchapp.app.MainActivity");
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, intent, PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(content)
                .setSmallIcon(android.R.drawable.ic_menu_recent_history)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build();
    }
}
