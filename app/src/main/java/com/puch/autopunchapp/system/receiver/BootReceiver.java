package com.puch.autopunchapp.system.receiver;

import com.puch.autopunchapp.core.base.AutoFeature;
import com.puch.autopunchapp.core.base.FeatureRegistry;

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
            for (AutoFeature feature : FeatureRegistry.getFeatures()) {
                if (feature.isEnabled(context)) {
                    feature.onModuleEnabled(context);
                }
            }
        }
    }
}
