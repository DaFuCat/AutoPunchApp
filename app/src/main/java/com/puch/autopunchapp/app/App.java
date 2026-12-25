package com.puch.autopunchapp.app;

import com.puch.autopunchapp.core.base.FeatureRegistry;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.feature.bilibili.BilibiliFeature;
import com.puch.autopunchapp.feature.checkin.CheckInFeature;
import com.puch.autopunchapp.feature.heybox.HeyboxFeature;
import com.puch.autopunchapp.feature.tieba.TiebaFeature;

import android.app.Application;

public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        AppLogger.init(this);
        AppLogger.log("应用启动，日志模块初始化完成");

        FeatureRegistry.register(new CheckInFeature());
        FeatureRegistry.register(new TiebaFeature());
        FeatureRegistry.register(new BilibiliFeature());
        FeatureRegistry.register(new HeyboxFeature());
    }
}
