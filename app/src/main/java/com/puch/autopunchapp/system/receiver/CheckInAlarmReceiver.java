package com.puch.autopunchapp.system.receiver;

import com.puch.autopunchapp.R;
import com.puch.autopunchapp.feature.checkin.foreground.CheckInForegroundService;
import com.puch.autopunchapp.core.util.AppLogger;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class CheckInAlarmReceiver extends BroadcastReceiver {
    private static final String TAG = "CheckInAlarmReceiver";

    public static final String ACTION_MORNING = "com.puch.autopunchapp.ALARM_MORNING";
    public static final String ACTION_EVENING = "com.puch.autopunchapp.ALARM_EVENING";
    public static final String ACTION_KEEP_ALIVE = "com.puch.autopunchapp.ALARM_KEEP_ALIVE";
    public static final String ACTION_MAKEUP = "com.puch.autopunchapp.ALARM_MAKEUP";
    public static final String ACTION_SIMULATE = "com.puch.autopunchapp.ALARM_SIMULATE";
    public static final String ACTION_TIEBA_SIGN = "com.puch.autopunchapp.ALARM_TIEBA_SIGN";
    public static final String EXTRA_HOUR = "extra_hour";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        AppLogger.log("闹钟触发: " + action);

        Intent serviceIntent = new Intent(context, CheckInForegroundService.class);
        int hour = intent.getIntExtra(EXTRA_HOUR, 19);

        switch (action) {
            case ACTION_MORNING:
                serviceIntent.setAction(CheckInForegroundService.ACTION_MORNING);
                break;
            case ACTION_EVENING:
                serviceIntent.setAction(CheckInForegroundService.ACTION_EVENING);
                break;
            case ACTION_KEEP_ALIVE:
                serviceIntent.setAction(CheckInForegroundService.ACTION_KEEP_ALIVE);
                break;
            case ACTION_MAKEUP:
                serviceIntent.setAction(CheckInForegroundService.ACTION_MAKEUP);
                serviceIntent.putExtra(CheckInForegroundService.EXTRA_HOUR, hour);
                break;
            case ACTION_TIEBA_SIGN:
                serviceIntent.setAction(CheckInForegroundService.ACTION_TIEBA_SIGN);
                break;
            case ACTION_SIMULATE:
                AppLogger.log("打卡");
                return;
            default:
                return;
        }

        context.startForegroundService(serviceIntent);
    }
}
