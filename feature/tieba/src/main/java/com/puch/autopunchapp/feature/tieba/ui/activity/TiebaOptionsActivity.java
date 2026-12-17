package com.puch.autopunchapp.feature.tieba.ui.activity;

import com.puch.autopunchapp.feature.tieba.R;
import com.puch.autopunchapp.core.util.AlarmScheduler;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;

import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.Switch;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class TiebaOptionsActivity extends AppCompatActivity {

    private CheckBox cbTiebaAuto;
    private Switch swTiebaService;
    private AppSettings settings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tieba_options);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("签到选项");
        }

        settings = new AppSettings(this);
        cbTiebaAuto = findViewById(R.id.cb_tieba_auto);
        swTiebaService = findViewById(R.id.sw_tieba_service);

        cbTiebaAuto.setChecked(settings.isEnableTiebaAuto());
        swTiebaService.setChecked(settings.isEnableTiebaService());

        cbTiebaAuto.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settings.setEnableTiebaAuto(isChecked);
        });

        swTiebaService.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settings.setEnableTiebaService(isChecked);
            if (isChecked) {
                AlarmScheduler.scheduleTiebaAlarm(this);
                AppLogger.log("贴吧自动签到服务启动");
                Toast.makeText(this, "贴吧签到服务已启动", Toast.LENGTH_SHORT).show();
            } else {
                AlarmScheduler.cancelTiebaAlarm(this);
                AppLogger.log("贴吧自动签到服务停止");
                Toast.makeText(this, "贴吧签到服务已停止", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
