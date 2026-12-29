package com.puch.autopunchapp.feature.heybox.ui.activity;

import com.puch.autopunchapp.feature.heybox.R;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;

import com.puch.autopunchapp.core.ui.ThemedActivity;

public class HeyboxSettingsActivity extends ThemedActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_heybox_settings);

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        ImageButton btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());

        View menuHeyboxAccount = findViewById(R.id.menu_heybox_account);
        View menuHeyboxOptions = findViewById(R.id.menu_heybox_options);

        menuHeyboxAccount.setOnClickListener(v -> {
            startActivity(new Intent(this, HeyboxAccountActivity.class));
        });

        menuHeyboxOptions.setOnClickListener(v -> {
            startActivity(new Intent(this, HeyboxOptionsActivity.class));
        });
    }
}
