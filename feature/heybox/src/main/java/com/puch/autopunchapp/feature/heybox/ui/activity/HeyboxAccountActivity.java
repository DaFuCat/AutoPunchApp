package com.puch.autopunchapp.feature.heybox.ui.activity;

import com.puch.autopunchapp.feature.heybox.R;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.heybox.manager.HeyboxLoginManager;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * 小黑盒账号信息配置页面
 * 用户需从小黑盒 App 抓包获取 pkey / x_xhh_tokenid / heybox_id / device_id 后填入
 */
public class HeyboxAccountActivity extends AppCompatActivity {

    private EditText etPkey;
    private EditText etToken;
    private EditText etHeyboxId;
    private EditText etDeviceId;
    private EditText etDeviceModel;
    private EditText etOsVersion;
    private Button btnSave;
    private Button btnVerify;
    private Button btnClear;
    private Button btnSmsLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_heybox_account);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("小黑盒账号信息");
        }

        initViews();
        loadSavedData();
    }

    private void initViews() {
        etPkey = findViewById(R.id.et_heybox_pkey);
        etToken = findViewById(R.id.et_heybox_token);
        etHeyboxId = findViewById(R.id.et_heybox_id);
        etDeviceId = findViewById(R.id.et_heybox_device_id);
        etDeviceModel = findViewById(R.id.et_heybox_device_model);
        etOsVersion = findViewById(R.id.et_heybox_os_version);
        btnSave = findViewById(R.id.btn_heybox_save);
        btnVerify = findViewById(R.id.btn_heybox_verify);
        btnClear = findViewById(R.id.btn_heybox_clear);
        btnSmsLogin = findViewById(R.id.btn_sms_login);

        btnSave.setOnClickListener(v -> saveAccount());
        btnVerify.setOnClickListener(v -> verifyAccount());
        btnClear.setOnClickListener(v -> clearAccount());
        btnSmsLogin.setOnClickListener(v -> startSmsLogin());
    }

    private void loadSavedData() {
        AppSettings s = new AppSettings(this);
        String cookie = s.getHeyboxCookie();
        etPkey.setText(HeyboxLoginManager.extractPkey(cookie));
        etToken.setText(HeyboxLoginManager.extractToken(cookie));
        etHeyboxId.setText(s.getHeyboxId());
        etDeviceId.setText(s.getHeyboxDeviceId());
        etDeviceModel.setText(s.getHeyboxDeviceModel());
        etOsVersion.setText(s.getHeyboxOsVersion());
    }

    private void saveAccount() {
        String pkey = etPkey.getText().toString().trim();
        String token = etToken.getText().toString().trim();
        String heyboxId = etHeyboxId.getText().toString().trim();
        String deviceId = etDeviceId.getText().toString().trim();
        String deviceModel = etDeviceModel.getText().toString().trim();
        String osVersion = etOsVersion.getText().toString().trim();

        if (pkey.isEmpty() || token.isEmpty() || heyboxId.isEmpty() || deviceId.isEmpty()) {
            Toast.makeText(this, "pkey、token、heybox_id、device_id 为必填项", Toast.LENGTH_LONG).show();
            return;
        }

        boolean success = HeyboxLoginManager.saveCredentials(this, pkey, token, heyboxId,
                deviceId, deviceModel, osVersion);

        if (success) {
            Toast.makeText(this, "账号信息已保存", Toast.LENGTH_SHORT).show();
            AppLogger.log("小黑盒账号信息已保存");
        } else {
            Toast.makeText(this, "保存失败", Toast.LENGTH_SHORT).show();
        }
    }

    private void verifyAccount() {
        if (!HeyboxLoginManager.isConfigured(this)) {
            Toast.makeText(this, "请先填写并保存凭据", Toast.LENGTH_LONG).show();
            return;
        }

        btnVerify.setEnabled(false);
        btnVerify.setText("校验中...");

        new Thread(() -> {
            HeyboxLoginManager.ValidationResult result = HeyboxLoginManager.validateSession(this);
            runOnUiThread(() -> {
                btnVerify.setEnabled(true);
                btnVerify.setText("校验登录态");
                if (result.valid) {
                    Toast.makeText(this, "登录态有效: " + result.userInfo.username, Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, "校验失败: " + result.message, Toast.LENGTH_LONG).show();
                }
            });
        }).start();
    }

    private void clearAccount() {
        HeyboxLoginManager.clearCredentials(this);
        etPkey.setText("");
        etToken.setText("");
        etHeyboxId.setText("");
        etDeviceId.setText("");
        Toast.makeText(this, "账号信息已清除", Toast.LENGTH_SHORT).show();
        AppLogger.log("小黑盒账号信息已清除");
    }

    private void startSmsLogin() {
        Intent intent = new Intent(this, HeyboxSmsLoginActivity.class);
        startActivity(intent);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
