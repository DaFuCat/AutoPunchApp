package com.puch.autopunchapp.feature.bilibili.ui.activity;

import com.puch.autopunchapp.feature.bilibili.R;
import com.puch.autopunchapp.core.util.AlarmScheduler;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;

import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.Switch;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class BilibiliOptionsActivity extends AppCompatActivity {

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
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("B站任务选项");
        }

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
            } else {
                AlarmScheduler.cancelBilibiliAlarm(this);
                AppLogger.log("B站助手自动任务已停用");
                Toast.makeText(this, "B站助手自动任务已停用", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
