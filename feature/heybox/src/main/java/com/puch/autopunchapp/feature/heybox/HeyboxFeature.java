package com.puch.autopunchapp.feature.heybox;

import com.puch.autopunchapp.core.base.AutoFeature;
import com.puch.autopunchapp.core.util.AlarmScheduler;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.heybox.ui.fragment.HeyboxSignFragment;

import android.content.Context;

import androidx.fragment.app.Fragment;

public class HeyboxFeature implements AutoFeature {

    @Override
    public String getFeatureId() {
        return "heybox";
    }

    @Override
    public String getFeatureTitle() {
        return "小黑盒";
    }

    @Override
    public int getNavItemId() {
        return 1004;
    }

    @Override
    public int getNavOrder() {
        return 4;
    }

    @Override
    public int getNavIconResId() {
        return com.puch.autopunchapp.core.R.drawable.ic_mist_box;
    }

    @Override
    public Fragment createFragment() {
        return new HeyboxSignFragment();
    }

    @Override
    public boolean isEnabled(Context context) {
        return new AppSettings(context).isEnableHeyboxModule();
    }

    @Override
    public void setEnabled(Context context, boolean enabled) {
        new AppSettings(context).setEnableHeyboxModule(enabled);
    }

    @Override
    public void onModuleEnabled(Context context) {
        AppSettings settings = new AppSettings(context);
        if (settings.isEnableHeyboxAuto()) {
            AlarmScheduler.scheduleHeyboxAlarm(context);
        }
    }

    @Override
    public void onModuleDisabled(Context context) {
        AlarmScheduler.cancelHeyboxAlarm(context);
    }
}
