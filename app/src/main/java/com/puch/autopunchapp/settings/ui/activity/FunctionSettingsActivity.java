package com.puch.autopunchapp.settings.ui.activity;

import com.puch.autopunchapp.R;
import com.puch.autopunchapp.core.util.AlarmScheduler;
import com.puch.autopunchapp.core.util.AppSettings;

import android.os.Bundle;
import android.widget.Switch;

import androidx.appcompat.app.AppCompatActivity;

public class FunctionSettingsActivity extends AppCompatActivity {

    private Switch switchCheckInModule;
    private Switch switchTiebaModule;
    private AppSettings appSettings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_function_settings);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("功能设置");
        }

        appSettings = new AppSettings(this);

        switchCheckInModule = findViewById(R.id.switch_check_in_module);
        switchTiebaModule = findViewById(R.id.switch_tieba_module);

        switchCheckInModule.setChecked(appSettings.isEnableCheckInModule());
        switchTiebaModule.setChecked(appSettings.isEnableTiebaModule());

        switchCheckInModule.setOnCheckedChangeListener((buttonView, isChecked) -> {
            appSettings.setEnableCheckInModule(isChecked);
            if (isChecked) {
                AlarmScheduler.scheduleCheckInAlarms(this);
            } else {
                AlarmScheduler.cancelCheckInAlarms(this);
            }
        });

        switchTiebaModule.setOnCheckedChangeListener((buttonView, isChecked) -> {
            appSettings.setEnableTiebaModule(isChecked);
            if (isChecked) {
                AlarmScheduler.scheduleTiebaAlarm(this);
            } else {
                AlarmScheduler.cancelTiebaAlarm(this);
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
