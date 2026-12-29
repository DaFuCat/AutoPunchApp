package com.puch.autopunchapp.feature.bilibili.ui.activity;

import com.puch.autopunchapp.feature.bilibili.R;
import com.puch.autopunchapp.core.util.AlarmScheduler;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.core.permission.TaskPermissionHelper;

import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.Switch;
import android.widget.Toast;

import com.puch.autopunchapp.core.ui.ThemedActivity;

public class BilibiliOptionsActivity extends ThemedActivity {

    private CheckBox cbDailyTask;
    private CheckBox cbLiveTask;
    private CheckBox cbMangaTask;
    private CheckBox cbVipTask;
    private CheckBox cbBigPointTask;
    private CheckBox cbAutoRun;
    private Switch swCharge;
    private AppSettings settings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bilibili_options);

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        ImageButton btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());

        settings = new AppSettings(this);
        cbDailyTask = findViewById(R.id.cb_bilibili_daily_task);
        cbLiveTask = findViewById(R.id.cb_bilibili_live_task);
        cbMangaTask = findViewById(R.id.cb_bilibili_manga_task);
        cbVipTask = findViewById(R.id.cb_bilibili_vip_task);
        cbBigPointTask = findViewById(R.id.cb_bilibili_bigpoint_task);
        cbAutoRun = findViewById(R.id.cb_bilibili_auto_run);
        swCharge = findViewById(R.id.sw_bilibili_charge);

        cbDailyTask.setChecked(settings.isEnableBilibiliDailyTask());
        cbLiveTask.setChecked(settings.isEnableBilibiliLiveTask());
        cbMangaTask.setChecked(settings.isEnableBilibiliMangaTask());
        cbVipTask.setChecked(settings.isEnableBilibiliVipTask());
        cbBigPointTask.setChecked(settings.isEnableBilibiliBigPointTask());
        cbAutoRun.setChecked(settings.isEnableBilibiliAuto());
        swCharge.setChecked(settings.isEnableBilibiliCharge());

        cbDailyTask.setOnCheckedChangeListener((v, isChecked) -> settings.setEnableBilibiliDailyTask(isChecked));
        cbLiveTask.setOnCheckedChangeListener((v, isChecked) -> settings.setEnableBilibiliLiveTask(isChecked));
        cbMangaTask.setOnCheckedChangeListener((v, isChecked) -> settings.setEnableBilibiliMangaTask(isChecked));
        cbVipTask.setOnCheckedChangeListener((v, isChecked) -> settings.setEnableBilibiliVipTask(isChecked));
        cbBigPointTask.setOnCheckedChangeListener((v, isChecked) -> settings.setEnableBilibiliBigPointTask(isChecked));
        swCharge.setOnCheckedChangeListener((v, isChecked) -> settings.setEnableBilibiliCharge(isChecked));

        cbAutoRun.setOnCheckedChangeListener((v, isChecked) -> {
            settings.setEnableBilibiliAuto(isChecked);
            if (isChecked) {
                AlarmScheduler.scheduleBilibiliAlarm(this);
                AppLogger.log("B站助手自动任务已启用");
                Toast.makeText(this, "B站助手自动任务已启用", Toast.LENGTH_SHORT).show();
                TaskPermissionHelper.promptIfMissing(this);
            } else {
                AlarmScheduler.cancelBilibiliAlarm(this);
                AppLogger.log("B站助手自动任务已停用");
                Toast.makeText(this, "B站助手自动任务已停用", Toast.LENGTH_SHORT).show();
            }
        });
    }

}
