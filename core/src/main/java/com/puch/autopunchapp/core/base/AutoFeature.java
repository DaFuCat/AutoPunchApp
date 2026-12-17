package com.puch.autopunchapp.core.base;

import android.content.Context;

import androidx.fragment.app.Fragment;

public interface AutoFeature {

    String getFeatureId();

    String getFeatureTitle();

    int getNavItemId();

    int getNavOrder();

    int getNavIconResId();

    Fragment createFragment();

    boolean isEnabled(Context context);

    void setEnabled(Context context, boolean enabled);

    void onModuleEnabled(Context context);

    void onModuleDisabled(Context context);
}
