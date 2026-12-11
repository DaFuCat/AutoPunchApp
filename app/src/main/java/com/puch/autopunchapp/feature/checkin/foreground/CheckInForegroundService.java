package com.puch.autopunchapp.feature.checkin.foreground;

import com.puch.autopunchapp.R;
import com.puch.autopunchapp.app.MainActivity;
import com.puch.autopunchapp.feature.checkin.task.CheckInTask;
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
import android.util.Log;

import androidx.core.app.NotificationCompat;

public class CheckInForegroundService extends Service {
    private static final String TAG = "CheckInForegroundService";
    private static final String CHANNEL_ID = "autopunch_channel";
    private static final int NOTIFICATION_ID = 1;

    public static final String ACTION_MORNING = "com.puch.autopunchapp.ACTION_MORNING";
    public static final String ACTION_EVENING = "com.puch.autopunchapp.ACTION_EVENING";
    public static final String ACTION_KEEP_ALIVE = "com.puch.autopunchapp.ACTION_KEEP_ALIVE";
    public static final String ACTION_MAKEUP = "com.puch.autopunchapp.ACTION_MAKEUP";
    public static final String ACTION_TIEBA_SIGN = "com.puch.autopunchapp.ACTION_TIEBA_SIGN";
    public static final String EXTRA_HOUR = "extra_hour";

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
                switch (action) {
                    case ACTION_MORNING:
                        new CheckInTask(this, CheckInTask.CheckInType.MORNING).execute();
                        break;
                    case ACTION_EVENING:
                        new CheckInTask(this, CheckInTask.CheckInType.EVENING).execute();
                        break;
                    case ACTION_KEEP_ALIVE:
                        new CheckInTask(this, CheckInTask.CheckInType.KEEP_ALIVE).execute();
                        break;
                    case ACTION_MAKEUP:
                        int hour = intent.getIntExtra(EXTRA_HOUR, 19);
                        new CheckInTask(this, CheckInTask.CheckInType.MAKEUP, hour).execute();
                        break;
                    case ACTION_TIEBA_SIGN:
                        AppSettings tiebaSettings = new AppSettings(this);
                        new TiebaSignTask(tiebaSettings).execute();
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

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "自动打卡服务",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("保持自动打卡服务在后台运行");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private Notification buildNotification(String action) {
        String title = "自动打卡运行中";
        String content = "正在执行: " + action;

        Intent intent = new Intent(this, MainActivity.class);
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
