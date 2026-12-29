package com.puch.autopunchapp.feature.heybox.ui.activity;

import com.puch.autopunchapp.feature.heybox.R;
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

public class HeyboxOptionsActivity extends ThemedActivity {

    private CheckBox cbHeyboxAuto;
    private Switch swHeyboxService;
    private AppSettings settings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_heybox_options);

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        ImageButton btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());

        settings = new AppSettings(this);
        cbHeyboxAuto = findViewById(R.id.cb_heybox_auto);
        swHeyboxService = findViewById(R.id.sw_heybox_service);

        boolean heyboxAutoEnabled = settings.isEnableHeyboxAuto();
        cbHeyboxAuto.setChecked(heyboxAutoEnabled);
        swHeyboxService.setChecked(heyboxAutoEnabled);

        cbHeyboxAuto.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settings.setEnableHeyboxAuto(isChecked);
            swHeyboxService.setChecked(isChecked);
        });

        swHeyboxService.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settings.setEnableHeyboxAuto(isChecked);
            cbHeyboxAuto.setChecked(isChecked);
            if (isChecked) {
                AlarmScheduler.scheduleHeyboxAlarm(this);
                AppLogger.log("小黑盒自动任务已启用");
                Toast.makeText(this, "小黑盒自动任务已启用", Toast.LENGTH_SHORT).show();
                TaskPermissionHelper.promptIfMissing(this);
            } else {
                AlarmScheduler.cancelHeyboxAlarm(this);
                AppLogger.log("小黑盒自动任务已停用");
                Toast.makeText(this, "小黑盒自动任务已停用", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
