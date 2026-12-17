package com.puch.autopunchapp.system.receiver;

import com.puch.autopunchapp.core.util.AlarmScheduler;
import com.puch.autopunchapp.core.util.AppSettings;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class BootReceiver extends BroadcastReceiver {
    private static final String TAG = "BootReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            Log.i(TAG, "开机完成，根据模块配置重新注册闹钟");
            AppSettings settings = new AppSettings(context);
            if (settings.isEnableCheckInModule()) {
                AlarmScheduler.scheduleCheckInAlarms(context);
            }
            if (settings.isEnableTiebaModule() && settings.isEnableTiebaAuto()) {
                AlarmScheduler.scheduleTiebaAlarm(context);
            }
        }
    }
}
