package com.puch.autopunchapp.feature.checkin.ui.activity;

import com.puch.autopunchapp.R;
import com.puch.autopunchapp.system.receiver.CheckInAlarmReceiver;
import com.puch.autopunchapp.system.service.TestReminderService;
import com.puch.autopunchapp.feature.checkin.service.AuthService;
import com.puch.autopunchapp.feature.checkin.service.RecordService;
import com.puch.autopunchapp.core.network.ApiClient;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.app.MainActivity;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class CheckInSettingsActivity extends AppCompatActivity {

    private EditText etUsername, etPassword, etBaiduApiKey, etBaiduSecretKey, etDeviceId;
    private CheckBox cbMorning, cbEvening, cbTest, cbSimulate;
    private Button btnSave, btnStart, btnStop, btnFetchDeviceId;
    private AppSettings settings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_check_in_settings);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("打卡设置");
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
        etUsername = findViewById(R.id.et_username);
        etPassword = findViewById(R.id.et_password);
        etBaiduApiKey = findViewById(R.id.et_baidu_api_key);
        etBaiduSecretKey = findViewById(R.id.et_baidu_secret_key);
        etDeviceId = findViewById(R.id.et_device_id);
        cbMorning = findViewById(R.id.cb_morning);
        cbEvening = findViewById(R.id.cb_evening);
        cbTest = findViewById(R.id.cb_test);
        cbSimulate = findViewById(R.id.cb_simulate);
        btnSave = findViewById(R.id.btn_save);
        btnStart = findViewById(R.id.btn_start);
        btnStop = findViewById(R.id.btn_stop);
        btnFetchDeviceId = findViewById(R.id.btn_fetch_device_id);

        btnSave.setOnClickListener(v -> saveSettings());
        btnFetchDeviceId.setOnClickListener(v -> fetchDeviceIdFromRecord());

        btnStart.setOnClickListener(v -> {
            MainActivity.scheduleCheckInAlarms(this);
            AppLogger.log("自动打卡服务启动");
            Toast.makeText(this, "打卡服务已启动", Toast.LENGTH_SHORT).show();
        });

        btnStop.setOnClickListener(v -> {
            MainActivity.cancelCheckInAlarms(this);
            AppLogger.log("自动打卡服务停止");
            Toast.makeText(this, "打卡服务已停止", Toast.LENGTH_SHORT).show();
        });
        cbTest.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settings.setEnableTest(isChecked);
            if (isChecked) {
                Toast.makeText(this, "测试模式已保存", Toast.LENGTH_SHORT).show();
            } else {
                stopTest();
            }
        });
        cbSimulate.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settings.setEnableSimulate(isChecked);
            if (isChecked) {
                scheduleSimulateAlarms();
            } else {
                cancelSimulateAlarms();
            }
        });
    }

    private void loadSettings() {
        etUsername.setText(settings.getUsername());
        etPassword.setText(settings.getPassword());
        etBaiduApiKey.setText(settings.getBaiduApiKey());
        etBaiduSecretKey.setText(settings.getBaiduSecretKey());
        etDeviceId.setText(settings.getDeviceId());
        cbMorning.setChecked(settings.isEnableMorning());
        cbEvening.setChecked(settings.isEnableEvening());
        cbTest.setChecked(settings.isEnableTest());
        cbSimulate.setChecked(settings.isEnableSimulate());
        AppLogger.log("打卡配置加载完成");
    }

    private void saveSettings() {
        settings.setUsername(etUsername.getText().toString().trim());
        settings.setPassword(etPassword.getText().toString().trim());
        settings.setBaiduApiKey(etBaiduApiKey.getText().toString().trim());
        settings.setBaiduSecretKey(etBaiduSecretKey.getText().toString().trim());
        settings.setDeviceId(etDeviceId.getText().toString().trim());
        settings.setEnableMorning(cbMorning.isChecked());
        settings.setEnableEvening(cbEvening.isChecked());
        settings.setEnableTest(cbTest.isChecked());
        settings.setEnableSimulate(cbSimulate.isChecked());
        AppLogger.log("打卡配置已保存");
        Toast.makeText(this, "打卡配置已保存", Toast.LENGTH_SHORT).show();
    }

    private void stopTest() {
        Intent intent = new Intent(this, TestReminderService.class);
        stopService(intent);
        AppLogger.log("测试模式已停止");
    }

    private void scheduleSimulateAlarms() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        long baseTime = System.currentTimeMillis();
        for (int i = 0; i < 4; i++) {
            long triggerTime = baseTime + (i * 3000);
            Intent intent = new Intent(this, CheckInAlarmReceiver.class);
            intent.setAction(CheckInAlarmReceiver.ACTION_SIMULATE);
            PendingIntent pi = PendingIntent.getBroadcast(this, 200 + i, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pi);
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pi);
            }
        }
        AppLogger.log("已设置4个模拟打卡闹钟，每3秒触发一次");
        Toast.makeText(this, "模拟打卡已设置，共4次", Toast.LENGTH_SHORT).show();
    }

    private void cancelSimulateAlarms() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        for (int i = 0; i < 4; i++) {
            Intent intent = new Intent(this, CheckInAlarmReceiver.class);
            intent.setAction(CheckInAlarmReceiver.ACTION_SIMULATE);
            PendingIntent pi = PendingIntent.getBroadcast(this, 200 + i, intent,
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
            if (pi != null) {
                alarmManager.cancel(pi);
                pi.cancel();
            }
        }
        AppLogger.log("已取消模拟打卡闹钟");
    }

    private void fetchDeviceIdFromRecord() {
        Toast.makeText(this, "正在获取设备ID...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            ApiClient apiClient = new ApiClient();
            AuthService authService = new AuthService(this, apiClient, settings);
            RecordService recordService = new RecordService(this, apiClient, settings, authService);
            String deviceId = recordService.fetchLatestDeviceId();

            runOnUiThread(() -> {
                if (deviceId != null && !deviceId.isEmpty()) {
                    etDeviceId.setText(deviceId);
                    AppLogger.log("已从打卡记录获取设备ID: " + deviceId);
                    Toast.makeText(this, "获取成功", Toast.LENGTH_SHORT).show();
                } else {
                    AppLogger.log("获取设备ID失败：打卡记录中未找到设备ID");
                    Toast.makeText(this, "获取失败：未找到设备ID，请检查登录状态或手动输入", Toast.LENGTH_LONG).show();
                }
            });
        }).start();
    }
}
