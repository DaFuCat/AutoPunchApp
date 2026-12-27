package com.puch.autopunchapp.feature.heybox.receiver;

import com.puch.autopunchapp.core.util.AlarmScheduler;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.feature.heybox.service.HeyboxForegroundService;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class HeyboxAlarmReceiver extends BroadcastReceiver {
    private static final String TAG = "HeyboxAlarmReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        AppLogger.log("闹钟触发: " + action);

        if (AlarmScheduler.ACTION_HEYBOX_SIGN.equals(action)) {
            AlarmScheduler.scheduleHeyboxAlarm(context);
            Intent serviceIntent = new Intent(context, HeyboxForegroundService.class);
            serviceIntent.setAction(HeyboxForegroundService.ACTION_HEYBOX_SIGN);
            try {
                context.startForegroundService(serviceIntent);
            } catch (RuntimeException e) {
                AppLogger.log(TAG + ": 启动小黑盒前台服务失败: " + e.getMessage());
            }
        }
    }
}
