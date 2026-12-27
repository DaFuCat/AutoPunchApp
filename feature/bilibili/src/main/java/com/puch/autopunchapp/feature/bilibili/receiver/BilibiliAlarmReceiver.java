package com.puch.autopunchapp.feature.bilibili.receiver;

import com.puch.autopunchapp.core.util.AlarmScheduler;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.feature.bilibili.service.BilibiliForegroundService;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BilibiliAlarmReceiver extends BroadcastReceiver {
    private static final String TAG = "BilibiliAlarmReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        AppLogger.log("闹钟触发: " + action);

        if (AlarmScheduler.ACTION_BILIBILI_SIGN.equals(action)) {
            AlarmScheduler.scheduleBilibiliAlarm(context);
            Intent serviceIntent = new Intent(context, BilibiliForegroundService.class);
            serviceIntent.setAction(BilibiliForegroundService.ACTION_BILIBILI_SIGN);
            try {
                context.startForegroundService(serviceIntent);
            } catch (RuntimeException e) {
                AppLogger.log(TAG + ": 启动B站前台服务失败: " + e.getMessage());
            }
        }
    }
}
