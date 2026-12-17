package com.puch.autopunchapp.feature.checkin.ui.activity;

import com.puch.autopunchapp.feature.checkin.R;
import com.puch.autopunchapp.core.network.ApiClient;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.checkin.service.AuthService;
import com.puch.autopunchapp.feature.checkin.service.RecordService;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class AccountInfoActivity extends AppCompatActivity {

    private EditText etUsername, etPassword, etBaiduApiKey, etBaiduSecretKey, etDeviceId;
    private Button btnFetchDeviceId;
    private AppSettings settings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_account_info);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("账号信息");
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

    @Override
    protected void onPause() {
        super.onPause();
        saveAccountInfo();
    }

    private void saveAccountInfo() {
        settings.setUsername(etUsername.getText().toString().trim());
        settings.setPassword(etPassword.getText().toString().trim());
        settings.setBaiduApiKey(etBaiduApiKey.getText().toString().trim());
        settings.setBaiduSecretKey(etBaiduSecretKey.getText().toString().trim());
        settings.setDeviceId(etDeviceId.getText().toString().trim());
    }

    private void initViews() {
        etUsername = findViewById(R.id.et_username);
        etPassword = findViewById(R.id.et_password);
        etBaiduApiKey = findViewById(R.id.et_baidu_api_key);
        etBaiduSecretKey = findViewById(R.id.et_baidu_secret_key);
        etDeviceId = findViewById(R.id.et_device_id);
        btnFetchDeviceId = findViewById(R.id.btn_fetch_device_id);

        btnFetchDeviceId.setOnClickListener(v -> fetchDeviceIdFromRecord());
    }

    private void loadSettings() {
        etUsername.setText(settings.getUsername());
        etPassword.setText(settings.getPassword());
        etBaiduApiKey.setText(settings.getBaiduApiKey());
        etBaiduSecretKey.setText(settings.getBaiduSecretKey());
        etDeviceId.setText(settings.getDeviceId());
    }

    private void fetchDeviceIdFromRecord() {
        Toast.makeText(this, getString(R.string.fetching_device_id), Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            ApiClient apiClient = new ApiClient();
            AuthService authService = new AuthService(this, apiClient, settings);
            RecordService recordService = new RecordService(this, apiClient, settings, authService);
            String deviceId = recordService.fetchLatestDeviceId();

            runOnUiThread(() -> {
                if (deviceId != null && !deviceId.isEmpty()) {
                    etDeviceId.setText(deviceId);
                    settings.setDeviceId(deviceId);
                    AppLogger.log("已从打卡记录获取设备ID: " + deviceId);
                    Toast.makeText(this, getString(R.string.fetch_success), Toast.LENGTH_SHORT).show();
                } else {
                    AppLogger.log("获取设备ID失败：打卡记录中未找到设备ID");
                    Toast.makeText(this, getString(R.string.fetch_device_id_failed), Toast.LENGTH_LONG).show();
                }
            });
        }).start();
    }
}
