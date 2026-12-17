package com.puch.autopunchapp.feature.checkin.ui.activity;

import com.puch.autopunchapp.feature.checkin.R;
import com.puch.autopunchapp.core.util.AlarmScheduler;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;

import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.Switch;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class CheckInOptionsActivity extends AppCompatActivity {

    private CheckBox cbMorning, cbEvening;
    private Switch swService;
    private AppSettings settings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_check_in_options);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("打卡选项");
        }

        settings = new AppSettings(this);
        initViews();
        loadSettings();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void initViews() {
        cbMorning = findViewById(R.id.cb_morning);
        cbEvening = findViewById(R.id.cb_evening);
        swService = findViewById(R.id.sw_service);

        cbMorning.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settings.setEnableMorning(isChecked);
        });

        cbEvening.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settings.setEnableEvening(isChecked);
        });

        swService.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settings.setEnableService(isChecked);
            if (isChecked) {
                AlarmScheduler.scheduleCheckInAlarms(this);
                AppLogger.log("自动打卡服务启动");
                Toast.makeText(this, getString(R.string.checkin_service_started), Toast.LENGTH_SHORT).show();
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
