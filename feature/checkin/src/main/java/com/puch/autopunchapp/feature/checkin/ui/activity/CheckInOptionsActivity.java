package com.puch.autopunchapp.feature.checkin.ui.activity;

import com.puch.autopunchapp.feature.checkin.R;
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

public class CheckInOptionsActivity extends ThemedActivity {

    private CheckBox cbMorning, cbEvening;
    private Switch swService;
    private AppSettings settings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_check_in_options);

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        ImageButton btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());

        settings = new AppSettings(this);
        initViews();
        loadSettings();
        initListeners();
    }

    private void initViews() {
        cbMorning = findViewById(R.id.cb_morning);
        cbEvening = findViewById(R.id.cb_evening);
        swService = findViewById(R.id.sw_service);
    }

    private void initListeners() {
        cbMorning.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settings.setEnableMorning(isChecked);
            if (settings.isEnableService()) {
                AlarmScheduler.scheduleCheckInAlarms(this);
                if (isChecked) {
                    TaskPermissionHelper.promptIfMissing(this);
                }
            }
        });

        cbEvening.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settings.setEnableEvening(isChecked);
            if (settings.isEnableService()) {
                AlarmScheduler.scheduleCheckInAlarms(this);
                if (isChecked) {
                    TaskPermissionHelper.promptIfMissing(this);
                }
            }
        });

        swService.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settings.setEnableService(isChecked);
            if (isChecked) {
                AlarmScheduler.scheduleCheckInAlarms(this);
                AppLogger.log("自动打卡服务启动");
                Toast.makeText(this, getString(R.string.checkin_service_started), Toast.LENGTH_SHORT).show();
                TaskPermissionHelper.promptIfMissing(this);
            } else {
                AlarmScheduler.cancelCheckInAlarms(this);
                AppLogger.log("自动打卡服务停止");
                Toast.makeText(this, getString(R.string.checkin_service_stopped), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadSettings() {
        cbMorning.setChecked(settings.isEnableMorning());
        cbEvening.setChecked(settings.isEnableEvening());
        swService.setChecked(settings.isEnableService());
    }
}
