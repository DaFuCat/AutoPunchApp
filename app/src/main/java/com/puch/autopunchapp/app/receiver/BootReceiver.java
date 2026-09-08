package com.puch.autopunchapp.app.receiver;

import com.puch.autopunchapp.R;
import com.puch.autopunchapp.activity.MainActivity;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class BootReceiver extends BroadcastReceiver {
    private static final String TAG = "BootReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            Log.i(TAG, "开机完成，重新注册打卡闹钟");
            MainActivity.scheduleAllAlarms(context);
        }
    }
}
