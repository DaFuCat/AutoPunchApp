package com.puch.autopunchapp.core.util;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

/**
 * 前台服务 Notification 工具类
 * 统一封装通知渠道创建和通知构建，消除各 Feature Service 的重复代码
 */
public final class NotificationHelper {

    private NotificationHelper() {
    }

    /**
     * 创建通知渠道（Android O+ 需要）
     */
    public static void createChannel(Context context, String channelId,
                                     String channelName, String description) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    channelId, channelName, NotificationManager.IMPORTANCE_LOW);
            channel.setDescription(description);
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    /**
     * 构建前台服务通知
     */
    public static Notification buildForegroundNotification(Context context, String channelId,
                                                           String title, String content) {
        Intent intent = new Intent();
        intent.setClassName(context.getPackageName(), "com.puch.autopunchapp.app.MainActivity");
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, 0, intent, PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(context, channelId)
                .setContentTitle(title)
                .setContentText(content)
                .setSmallIcon(android.R.drawable.ic_menu_recent_history)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build();
    }
}
