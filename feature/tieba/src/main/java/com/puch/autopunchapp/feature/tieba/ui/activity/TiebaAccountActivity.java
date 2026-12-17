package com.puch.autopunchapp.feature.tieba.ui.activity;

import com.puch.autopunchapp.feature.tieba.R;
import com.puch.autopunchapp.core.util.AppSettings;

import android.os.Bundle;
import android.view.MotionEvent;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

public class TiebaAccountActivity extends AppCompatActivity {

    private EditText etTiebaCookie, etTiebaUserId;
    private AppSettings settings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tieba_account);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("账号信息");
        }

        settings = new AppSettings(this);
        etTiebaCookie = findViewById(R.id.et_tieba_cookie);
        etTiebaUserId = findViewById(R.id.et_tieba_user_id);

        etTiebaCookie.setText(settings.getTiebaCookie());
        etTiebaUserId.setText(settings.getTiebaUserId());

        etTiebaCookie.setOnTouchListener((v, event) -> {
            v.getParent().requestDisallowInterceptTouchEvent(true);
            if ((event.getAction() & MotionEvent.ACTION_MASK) == MotionEvent.ACTION_UP) {
                v.getParent().requestDisallowInterceptTouchEvent(false);
            }
            return false;
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    protected void onPause() {
        super.onPause();
        settings.setTiebaCookie(etTiebaCookie.getText().toString().trim());
        settings.setTiebaUserId(etTiebaUserId.getText().toString().trim());
    }
}
