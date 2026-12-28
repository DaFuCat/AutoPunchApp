package com.puch.autopunchapp.feature.checkin;

import com.puch.autopunchapp.core.base.AutoFeature;
import com.puch.autopunchapp.core.util.AlarmScheduler;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.checkin.ui.fragment.CheckInFragment;

import android.content.Context;

import androidx.fragment.app.Fragment;

public class CheckInFeature implements AutoFeature {

    @Override
    public String getFeatureId() {
        return "checkin";
    }

    @Override
    public String getFeatureTitle() {
        return "上班打卡";
    }

    @Override
    public int getNavItemId() {
        return 1001;
    }

    @Override
    public int getNavOrder() {
        return 1;
    }

    @Override
    public int getNavIconResId() {
        return com.puch.autopunchapp.core.R.drawable.ic_mist_calendar_check;
    }

    @Override
    public Fragment createFragment() {
        return new CheckInFragment();
    }

    @Override
    public boolean isEnabled(Context context) {
        return new AppSettings(context).isEnableCheckInModule();
    }

    @Override
    public void setEnabled(Context context, boolean enabled) {
        new AppSettings(context).setEnableCheckInModule(enabled);
    }

    @Override
    public void onModuleEnabled(Context context) {
        AppSettings settings = new AppSettings(context);
        if (settings.isEnableService()) {
            AlarmScheduler.scheduleCheckInAlarms(context);
        }
    }

    @Override
    public void onModuleDisabled(Context context) {
        AlarmScheduler.cancelCheckInAlarms(context);
    }
}
