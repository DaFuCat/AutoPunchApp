package com.puch.autopunchapp.feature.tieba.ui.activity;

import com.puch.autopunchapp.feature.tieba.R;
import com.puch.autopunchapp.core.util.AppSettings;

import android.os.Bundle;
import android.view.MotionEvent;
import android.widget.EditText;
import android.widget.ImageButton;

import com.puch.autopunchapp.core.ui.ThemedActivity;

public class TiebaAccountActivity extends ThemedActivity {

    private EditText etTiebaCookie, etTiebaUserId;
    private AppSettings settings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tieba_account);

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        ImageButton btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());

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
    protected void onPause() {
        super.onPause();
        settings.setTiebaCookie(etTiebaCookie.getText().toString().trim());
        settings.setTiebaUserId(etTiebaUserId.getText().toString().trim());
    }
}
