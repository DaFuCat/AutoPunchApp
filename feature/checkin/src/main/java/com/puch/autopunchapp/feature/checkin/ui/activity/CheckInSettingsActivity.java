package com.puch.autopunchapp.feature.checkin.ui.activity;

import com.puch.autopunchapp.feature.checkin.R;
import com.puch.autopunchapp.feature.checkin.ui.activity.AccountInfoActivity;
import com.puch.autopunchapp.feature.checkin.ui.activity.AddressManageActivity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

public class CheckInSettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_check_in_settings);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("打卡设置");
        }

        LinearLayout menuAccountInfo = findViewById(R.id.menu_account_info);
        LinearLayout menuCheckInOptions = findViewById(R.id.menu_check_in_options);
        LinearLayout menuAddressManage = findViewById(R.id.menu_address_manage);

        menuAccountInfo.setOnClickListener(v -> {
            startActivity(new Intent(this, AccountInfoActivity.class));
        });

        menuCheckInOptions.setOnClickListener(v -> {
            startActivity(new Intent(this, CheckInOptionsActivity.class));
        });

        menuAddressManage.setOnClickListener(v -> {
            startActivity(new Intent(this, AddressManageActivity.class));
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
