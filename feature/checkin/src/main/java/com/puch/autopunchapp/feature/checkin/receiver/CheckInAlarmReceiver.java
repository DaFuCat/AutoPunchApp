package com.puch.autopunchapp.feature.checkin.receiver;

import com.puch.autopunchapp.core.util.AlarmScheduler;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.feature.checkin.service.CheckInForegroundService;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class CheckInAlarmReceiver extends BroadcastReceiver {
    private static final String TAG = "CheckInAlarmReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        AppLogger.log("闹钟触发: " + action);

        Intent serviceIntent = new Intent(context, CheckInForegroundService.class);
        int hour = intent.getIntExtra(AlarmScheduler.EXTRA_HOUR, 19);

        switch (action) {
            case AlarmScheduler.ACTION_MORNING:
                serviceIntent.setAction(CheckInForegroundService.ACTION_MORNING);
                break;
            case AlarmScheduler.ACTION_EVENING:
                serviceIntent.setAction(CheckInForegroundService.ACTION_EVENING);
                break;
            case AlarmScheduler.ACTION_KEEP_ALIVE:
                serviceIntent.setAction(CheckInForegroundService.ACTION_KEEP_ALIVE);
                break;
            case AlarmScheduler.ACTION_MAKEUP:
                serviceIntent.setAction(CheckInForegroundService.ACTION_MAKEUP);
                serviceIntent.putExtra(CheckInForegroundService.EXTRA_HOUR, hour);
                break;
            case AlarmScheduler.ACTION_SIMULATE:
                AppLogger.log("打卡");
                return;
            default:
                return;
        }

        // 先预约下一次（每日任务会排到下一天，保活会排到 20 分钟后），
        // 即使前台服务启动失败也不会中断后续计划。
        AlarmScheduler.scheduleCheckInAlarms(context);
        try {
            context.startForegroundService(serviceIntent);
        } catch (RuntimeException e) {
            AppLogger.log(TAG + ": 启动打卡前台服务失败: " + e.getMessage());
        }
    }
}
