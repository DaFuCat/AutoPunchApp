package com.puch.autopunchapp.feature.bilibili.ui.activity;

import com.puch.autopunchapp.feature.bilibili.R;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import com.puch.autopunchapp.core.ui.ThemedActivity;

public class BilibiliAccountActivity extends ThemedActivity {

    private EditText etCookie;
    private EditText etChargeUpId;
    private Button btnSave;
    private AppSettings settings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bilibili_account);

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        ImageButton btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());

        settings = new AppSettings(this);
        etCookie = findViewById(R.id.et_bilibili_cookie);
        etChargeUpId = findViewById(R.id.et_bilibili_charge_up_id);
        btnSave = findViewById(R.id.btn_bilibili_save);

        etCookie.setText(settings.getBilibiliCookie());
        etChargeUpId.setText(settings.getBilibiliChargeUpId());

        btnSave.setOnClickListener(v -> saveAccount());
    }

    private void saveAccount() {
        String cookie = etCookie.getText().toString().trim();
        String chargeUpId = etChargeUpId.getText().toString().trim();

        settings.setBilibiliCookie(cookie);
        settings.setBilibiliChargeUpId(chargeUpId);

        Toast.makeText(this, "账号信息已保存", Toast.LENGTH_SHORT).show();
        AppLogger.log("B站账号信息已保存");
    }

}
