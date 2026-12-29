package com.puch.autopunchapp.feature.tieba.ui.activity;

import com.puch.autopunchapp.feature.tieba.R;
import com.puch.autopunchapp.feature.tieba.ui.activity.TiebaAccountActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;

import com.puch.autopunchapp.core.ui.ThemedActivity;

public class TiebaSettingsActivity extends ThemedActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tieba_settings);

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        ImageButton btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());

        View menuTiebaAccount = findViewById(R.id.menu_tieba_account);
        View menuTiebaOptions = findViewById(R.id.menu_tieba_options);

        menuTiebaAccount.setOnClickListener(v -> {
            startActivity(new Intent(this, TiebaAccountActivity.class));
        });

        menuTiebaOptions.setOnClickListener(v -> {
            startActivity(new Intent(this, TiebaOptionsActivity.class));
        });
    }
}
