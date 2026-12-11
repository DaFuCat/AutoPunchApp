package com.puch.autopunchapp.feature.tieba.ui.activity;

import com.puch.autopunchapp.R;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.app.MainActivity;

import android.os.Bundle;
import android.view.MotionEvent;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class TiebaSettingsActivity extends AppCompatActivity {

    private EditText etTiebaCookie, etTiebaUserId;
    private CheckBox cbTiebaAuto;
    private Button btnSave, btnStart, btnStop;
    private AppSettings settings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tieba_settings);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("贴吧签到设置");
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
        etTiebaCookie = findViewById(R.id.et_tieba_cookie);
        etTiebaUserId = findViewById(R.id.et_tieba_user_id);
        cbTiebaAuto = findViewById(R.id.cb_tieba_auto);
        btnSave = findViewById(R.id.btn_save);
        btnStart = findViewById(R.id.btn_start);
        btnStop = findViewById(R.id.btn_stop);

        btnSave.setOnClickListener(v -> saveSettings());

        btnStart.setOnClickListener(v -> {
            MainActivity.scheduleTiebaAlarm(this);
            AppLogger.log("贴吧自动签到服务启动");
            Toast.makeText(this, "贴吧签到服务已启动", Toast.LENGTH_SHORT).show();
        });

        btnStop.setOnClickListener(v -> {
            MainActivity.cancelTiebaAlarm(this);
            AppLogger.log("贴吧自动签到服务停止");
            Toast.makeText(this, "贴吧签到服务已停止", Toast.LENGTH_SHORT).show();
        });

        etTiebaCookie.setOnTouchListener((v, event) -> {
            v.getParent().requestDisallowInterceptTouchEvent(true);
            if ((event.getAction() & MotionEvent.ACTION_MASK) == MotionEvent.ACTION_UP) {
                v.getParent().requestDisallowInterceptTouchEvent(false);
            }
            return false;
        });
    }

    private void loadSettings() {
        etTiebaCookie.setText(settings.getTiebaCookie());
        etTiebaUserId.setText(settings.getTiebaUserId());
        cbTiebaAuto.setChecked(settings.isEnableTiebaAuto());
        AppLogger.log("贴吧配置加载完成");
    }

    private void saveSettings() {
        settings.setTiebaCookie(etTiebaCookie.getText().toString().trim());
        settings.setTiebaUserId(etTiebaUserId.getText().toString().trim());
        settings.setEnableTiebaAuto(cbTiebaAuto.isChecked());
        AppLogger.log("贴吧配置已保存");
        Toast.makeText(this, "贴吧配置已保存", Toast.LENGTH_SHORT).show();
    }
}
