package com.puch.autopunchapp.feature.heybox.ui.activity;

import com.puch.autopunchapp.feature.heybox.R;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.feature.heybox.api.HeyboxApiClient;
import com.puch.autopunchapp.feature.heybox.api.HeyboxDeviceTokenHelper;
import com.puch.autopunchapp.feature.heybox.manager.HeyboxLoginManager;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 小黑盒短信验证码登录页面
 * 流程：获取设备令牌 → 输入手机号 → 发送验证码 → 输入验证码 → 完成登录
 */
public class HeyboxSmsLoginActivity extends AppCompatActivity {

    private EditText etPhone;
    private EditText etCode;
    private Button btnSendCode;
    private Button btnLogin;

    private String deviceToken;
    private String normalizedPhone;
    private final AtomicBoolean isSending = new AtomicBoolean(false);
    private final Handler countdownHandler = new Handler(Looper.getMainLooper());
    private int countdownSeconds = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_heybox_sms_login);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("短信登录小黑盒");
        }

        initViews();
        fetchDeviceToken();
    }

    private void initViews() {
        etPhone = findViewById(R.id.et_phone);
        etCode = findViewById(R.id.et_code);
        btnSendCode = findViewById(R.id.btn_send_code);
        btnLogin = findViewById(R.id.btn_login);

        btnSendCode.setOnClickListener(v -> sendCode());
        btnLogin.setOnClickListener(v -> doLogin());

        etPhone.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                btnSendCode.setEnabled(s.length() >= 7 && countdownSeconds == 0);
            }
        });

        etCode.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                btnLogin.setEnabled(s.length() >= 4 && deviceToken != null);
            }
        });

        btnSendCode.setEnabled(false);
        btnLogin.setEnabled(false);
    }

    /**
     * 获取设备令牌
     */
    private void fetchDeviceToken() {
        Toast.makeText(this, "正在初始化设备信息...", Toast.LENGTH_SHORT).show();
        AppLogger.log("小黑盒短信登录: 开始获取设备令牌");

        HeyboxDeviceTokenHelper.fetchDeviceToken(this, new HeyboxDeviceTokenHelper.TokenCallback() {
            @Override
            public void onSuccess(String token) {
                deviceToken = token;
                runOnUiThread(() -> {
                    Toast.makeText(HeyboxSmsLoginActivity.this, "设备初始化完成", Toast.LENGTH_SHORT).show();
                    btnSendCode.setEnabled(etPhone.getText().length() >= 7);
                    AppLogger.log("小黑盒短信登录: 设备令牌获取成功");
                });
            }

            @Override
            public void onFailure(String error) {
                runOnUiThread(() -> {
                    Toast.makeText(HeyboxSmsLoginActivity.this, "设备初始化失败: " + error, Toast.LENGTH_LONG).show();
                    AppLogger.log("小黑盒短信登录: 设备令牌获取失败: " + error);
                });
            }
        });
    }

    /**
     * 发送验证码
     */
    private void sendCode() {
        if (isSending.get()) return;

        String phoneInput = etPhone.getText().toString().trim();
        try {
            normalizedPhone = HeyboxLoginManager.normalizePhone(phoneInput);
        } catch (IllegalArgumentException e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }

        if (deviceToken == null || deviceToken.isEmpty()) {
            Toast.makeText(this, "设备令牌未就绪，请稍后重试", Toast.LENGTH_LONG).show();
            return;
        }

        isSending.set(true);
        btnSendCode.setEnabled(false);
        btnSendCode.setText("发送中...");

        new Thread(() -> {
            HeyboxApiClient.SendCodeResult result = HeyboxLoginManager.sendLoginCode(this, normalizedPhone, deviceToken);
            runOnUiThread(() -> {
                isSending.set(false);
                if (result.success) {
                    Toast.makeText(this, "验证码已发送至尾号 " + normalizedPhone.substring(normalizedPhone.length() - 4), Toast.LENGTH_LONG).show();
                    startCountdown();
                    AppLogger.log("小黑盒短信登录: 验证码已发送");
                } else {
                    Toast.makeText(this, "发送验证码失败: " + result.message, Toast.LENGTH_LONG).show();
                    btnSendCode.setEnabled(true);
                    btnSendCode.setText("获取验证码");
                    AppLogger.log("小黑盒短信登录: 发送验证码失败: " + result.message);
                }
            });
        }).start();
    }

    /**
     * 执行登录
     */
    private void doLogin() {
        String code = etCode.getText().toString().trim();
        if (code.isEmpty()) {
            Toast.makeText(this, "请输入验证码", Toast.LENGTH_SHORT).show();
            return;
        }
        if (normalizedPhone == null || deviceToken == null) {
            Toast.makeText(this, "请先获取验证码", Toast.LENGTH_SHORT).show();
            return;
        }

        btnLogin.setEnabled(false);
        btnLogin.setText("登录中...");

        new Thread(() -> {
            HeyboxLoginManager.SmsLoginResult result =
                    HeyboxLoginManager.verifyLoginCode(this, normalizedPhone, code, deviceToken);

            runOnUiThread(() -> {
                btnLogin.setEnabled(true);
                btnLogin.setText("登录");

                if (result.success) {
                    Toast.makeText(this, "登录成功: " + result.data.nickname, Toast.LENGTH_LONG).show();
                    AppLogger.log("小黑盒短信登录: 登录成功 " + result.data.nickname);
                    setResult(RESULT_OK);
                    finish();
                } else {
                    String err = result.message != null && !result.message.isEmpty() ? result.message : "登录失败，请检查验证码后重试";
                    Toast.makeText(this, "登录失败: " + err, Toast.LENGTH_LONG).show();
                    AppLogger.log("小黑盒短信登录: 登录失败 " + err);
                }
            });
        }).start();
    }

    /**
     * 倒计时
     */
    private void startCountdown() {
        countdownSeconds = 60;
        btnSendCode.setEnabled(false);
        btnSendCode.setText(countdownSeconds + "秒后重试");

        Runnable tick = new Runnable() {
            @Override
            public void run() {
                countdownSeconds--;
                if (countdownSeconds > 0) {
                    btnSendCode.setText(countdownSeconds + "秒后重试");
                    countdownHandler.postDelayed(this, 1000);
                } else {
                    btnSendCode.setEnabled(etPhone.getText().length() >= 7);
                    btnSendCode.setText("获取验证码");
                }
            }
        };
        countdownHandler.postDelayed(tick, 1000);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        countdownHandler.removeCallbacksAndMessages(null);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
