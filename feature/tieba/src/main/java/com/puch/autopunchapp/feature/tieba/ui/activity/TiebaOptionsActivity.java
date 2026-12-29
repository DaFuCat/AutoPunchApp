package com.puch.autopunchapp.feature.tieba.ui.activity;

import com.puch.autopunchapp.feature.tieba.R;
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

public class TiebaOptionsActivity extends ThemedActivity {

    private CheckBox cbTiebaAuto;
    private Switch swTiebaService;
    private AppSettings settings;
    private boolean syncingToggles;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tieba_options);

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        ImageButton btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());

        settings = new AppSettings(this);
        cbTiebaAuto = findViewById(R.id.cb_tieba_auto);
        swTiebaService = findViewById(R.id.sw_tieba_service);

        // 两个控件实际控制同一个自动任务：统一历史遗留的两个开关值，避免只开其中一个导致不续期。
        boolean enabled = settings.isTiebaAutoTaskEnabled();
        settings.setTiebaAutoTaskEnabled(enabled);
        syncingToggles = true;
        cbTiebaAuto.setChecked(enabled);
        swTiebaService.setChecked(enabled);
        syncingToggles = false;

        cbTiebaAuto.setOnCheckedChangeListener((buttonView, isChecked) -> applyAutoToggle(isChecked));
        swTiebaService.setOnCheckedChangeListener((buttonView, isChecked) -> applyAutoToggle(isChecked));
    }

    private void applyAutoToggle(boolean enabled) {
        if (syncingToggles) {
            return;
        }
        settings.setTiebaAutoTaskEnabled(enabled);
        syncingToggles = true;
        cbTiebaAuto.setChecked(enabled);
        swTiebaService.setChecked(enabled);
        syncingToggles = false;

        if (enabled) {
            AlarmScheduler.scheduleTiebaAlarm(this);
            AppLogger.log("贴吧自动签到服务启动");
            Toast.makeText(this, "贴吧签到服务已启动", Toast.LENGTH_SHORT).show();
            TaskPermissionHelper.promptIfMissing(this);
        } else {
            AlarmScheduler.cancelTiebaAlarm(this);
            AppLogger.log("贴吧自动签到服务停止");
            Toast.makeText(this, "贴吧签到服务已停止", Toast.LENGTH_SHORT).show();
        }
    }
}
