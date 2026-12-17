package com.puch.autopunchapp.feature.tieba.ui.activity;

import com.puch.autopunchapp.feature.tieba.R;
import com.puch.autopunchapp.feature.tieba.ui.activity.TiebaAccountActivity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

public class TiebaSettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tieba_settings);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("贴吧签到设置");
        }

        LinearLayout menuTiebaAccount = findViewById(R.id.menu_tieba_account);
        LinearLayout menuTiebaOptions = findViewById(R.id.menu_tieba_options);

        menuTiebaAccount.setOnClickListener(v -> {
            startActivity(new Intent(this, TiebaAccountActivity.class));
        });

        menuTiebaOptions.setOnClickListener(v -> {
            startActivity(new Intent(this, TiebaOptionsActivity.class));
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
