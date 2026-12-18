package com.puch.autopunchapp.feature.bilibili.ui.activity;

import com.puch.autopunchapp.feature.bilibili.R;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

public class BilibiliSettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bilibili_settings);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("B站助手设置");
        }

        LinearLayout menuBilibiliAccount = findViewById(R.id.menu_bilibili_account);
        LinearLayout menuBilibiliOptions = findViewById(R.id.menu_bilibili_options);

        menuBilibiliAccount.setOnClickListener(v -> {
            startActivity(new Intent(this, BilibiliAccountActivity.class));
        });

        menuBilibiliOptions.setOnClickListener(v -> {
            startActivity(new Intent(this, BilibiliOptionsActivity.class));
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
