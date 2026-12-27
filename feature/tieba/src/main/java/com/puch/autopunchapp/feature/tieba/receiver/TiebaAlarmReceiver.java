package com.puch.autopunchapp.feature.tieba.receiver;

import com.puch.autopunchapp.core.util.AlarmScheduler;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.feature.tieba.service.TiebaForegroundService;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class TiebaAlarmReceiver extends BroadcastReceiver {
    private static final String TAG = "TiebaAlarmReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        AppLogger.log("闹钟触发: " + action);

        if (AlarmScheduler.ACTION_TIEBA_SIGN.equals(action)) {
            AlarmScheduler.scheduleTiebaAlarm(context);
            Intent serviceIntent = new Intent(context, TiebaForegroundService.class);
            serviceIntent.setAction(TiebaForegroundService.ACTION_TIEBA_SIGN);
            try {
                context.startForegroundService(serviceIntent);
            } catch (RuntimeException e) {
                AppLogger.log(TAG + ": 启动贴吧前台服务失败: " + e.getMessage());
            }
        }
    }
}
