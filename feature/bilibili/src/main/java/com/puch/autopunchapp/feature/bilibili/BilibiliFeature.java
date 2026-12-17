package com.puch.autopunchapp.feature.bilibili;

import com.puch.autopunchapp.core.base.AutoFeature;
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
        return android.R.drawable.ic_menu_slideshow;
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
        // TODO: 调度B站签到闹钟
    }

    @Override
    public void onModuleDisabled(Context context) {
        // TODO: 取消B站签到闹钟
    }
}
