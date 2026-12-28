package com.puch.autopunchapp.feature.tieba;

import com.puch.autopunchapp.core.base.AutoFeature;
import com.puch.autopunchapp.core.util.AlarmScheduler;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.tieba.ui.fragment.TiebaSignFragment;

import android.content.Context;

import androidx.fragment.app.Fragment;

public class TiebaFeature implements AutoFeature {

    @Override
    public String getFeatureId() {
        return "tieba";
    }

    @Override
    public String getFeatureTitle() {
        return "贴吧签到";
    }

    @Override
    public int getNavItemId() {
        return 1002;
    }

    @Override
    public int getNavOrder() {
        return 2;
    }

    @Override
    public int getNavIconResId() {
        return com.puch.autopunchapp.core.R.drawable.ic_mist_chat;
    }

    @Override
    public Fragment createFragment() {
        return new TiebaSignFragment();
    }

    @Override
    public boolean isEnabled(Context context) {
        return new AppSettings(context).isEnableTiebaModule();
    }

    @Override
    public void setEnabled(Context context, boolean enabled) {
        new AppSettings(context).setEnableTiebaModule(enabled);
    }

    @Override
    public void onModuleEnabled(Context context) {
        AppSettings settings = new AppSettings(context);
        if (settings.isTiebaAutoTaskEnabled()) {
            AlarmScheduler.scheduleTiebaAlarm(context);
        }
    }

    @Override
    public void onModuleDisabled(Context context) {
        AlarmScheduler.cancelTiebaAlarm(context);
    }
}
