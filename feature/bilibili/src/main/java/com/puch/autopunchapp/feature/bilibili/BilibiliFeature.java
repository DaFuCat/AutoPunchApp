package com.puch.autopunchapp.feature.bilibili;

import com.puch.autopunchapp.core.base.AutoFeature;
import com.puch.autopunchapp.core.util.AlarmScheduler;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.bilibili.ui.fragment.BilibiliSignFragment;

import android.content.Context;

import androidx.fragment.app.Fragment;

public class BilibiliFeature implements AutoFeature {

    @Override
    public String getFeatureId() {
        return "bilibili";
    }

    @Override
    public String getFeatureTitle() {
        return "B站助手";
    }

    @Override
    public int getNavItemId() {
        return 1003;
    }

    @Override
    public int getNavOrder() {
        return 3;
    }

    @Override
    public int getNavIconResId() {
        return com.puch.autopunchapp.core.R.drawable.ic_mist_play_box;
    }

    @Override
    public Fragment createFragment() {
        return new BilibiliSignFragment();
    }

    @Override
    public boolean isEnabled(Context context) {
        return new AppSettings(context).isEnableBilibiliModule();
    }

    @Override
    public void setEnabled(Context context, boolean enabled) {
        new AppSettings(context).setEnableBilibiliModule(enabled);
    }

    @Override
    public void onModuleEnabled(Context context) {
        AppSettings settings = new AppSettings(context);
        if (settings.isEnableBilibiliAuto()) {
            AlarmScheduler.scheduleBilibiliAlarm(context);
        }
    }

    @Override
    public void onModuleDisabled(Context context) {
        AlarmScheduler.cancelBilibiliAlarm(context);
    }
}
