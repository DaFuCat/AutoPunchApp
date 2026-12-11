package com.puch.autopunchapp.system.service;

import com.puch.autopunchapp.R;
import com.puch.autopunchapp.app.MainActivity;
import com.puch.autopunchapp.core.util.AppLogger;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import androidx.core.app.NotificationCompat;

public class TestReminderService extends Service {
    private static final String CHANNEL_ID = "autopunch_channel";
    private static final int FOREGROUND_ID = 2;

    private Handler handler;
    private Runnable runnable;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            Notification notification = buildForegroundNotification();
            startForeground(FOREGROUND_ID, notification);

            if (handler != null && runnable != null) {
                handler.removeCallbacks(runnable);
            }

            handler = new Handler(Looper.getMainLooper());
            runnable = new Runnable() {
                @Override
                public void run() {
                    sendTestNotification();
                    handler.postDelayed(this, 5000);
                }
            };
            handler.post(runnable);
        } catch (Exception e) {
            AppLogger.log("测试服务异常: " + e.getMessage());
            stopSelf(startId);
        }

        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (handler != null && runnable != null) {
            handler.removeCallbacks(runnable);
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "自动打卡服务",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private Notification buildForegroundNotification() {
        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, intent, PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("测试模式运行中")
                .setContentText("每5秒发送一次测试提醒")
                .setSmallIcon(android.R.drawable.ic_menu_recent_history)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build();
    }

    private void sendTestNotification() {
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                    .setContentTitle("测试提醒")
                    .setContentText("hello")
                    .setSmallIcon(android.R.drawable.ic_menu_recent_history)
                    .setAutoCancel(true)
                    .build();
            manager.notify((int) System.currentTimeMillis(), notification);
        }
    }
}
