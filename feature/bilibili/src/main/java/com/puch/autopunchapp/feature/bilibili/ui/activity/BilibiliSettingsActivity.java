package com.puch.autopunchapp.feature.bilibili.ui.activity;

import com.puch.autopunchapp.feature.bilibili.R;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;

import com.puch.autopunchapp.core.ui.ThemedActivity;

public class BilibiliSettingsActivity extends ThemedActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bilibili_settings);

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        ImageButton btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());

        View menuBilibiliAccount = findViewById(R.id.menu_bilibili_account);
        View menuBilibiliOptions = findViewById(R.id.menu_bilibili_options);

        menuBilibiliAccount.setOnClickListener(v -> {
            startActivity(new Intent(this, BilibiliAccountActivity.class));
        });

        menuBilibiliOptions.setOnClickListener(v -> {
            startActivity(new Intent(this, BilibiliOptionsActivity.class));
        });
    }
}
