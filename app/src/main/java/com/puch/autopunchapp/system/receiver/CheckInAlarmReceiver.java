package com.puch.autopunchapp.system.receiver;

import com.puch.autopunchapp.R;
import com.puch.autopunchapp.core.util.AlarmScheduler;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.system.service.CheckInForegroundService;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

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
            case AlarmScheduler.ACTION_TIEBA_SIGN:
                serviceIntent.setAction(CheckInForegroundService.ACTION_TIEBA_SIGN);
                break;
            case AlarmScheduler.ACTION_SIMULATE:
                AppLogger.log("打卡");
                return;
            default:
                return;
        }

        context.startForegroundService(serviceIntent);
    }
}
