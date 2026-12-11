package com.puch.autopunchapp.app;

import android.app.Application;

import com.puch.autopunchapp.core.util.AppLogger;

public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        AppLogger.init(this);
        AppLogger.log("应用启动，日志模块初始化完成");
    }
}
