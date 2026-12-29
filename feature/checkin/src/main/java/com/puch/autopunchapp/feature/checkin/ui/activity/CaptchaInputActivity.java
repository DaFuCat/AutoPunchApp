package com.puch.autopunchapp.feature.checkin.ui.activity;

import com.puch.autopunchapp.feature.checkin.R;
import com.puch.autopunchapp.feature.checkin.service.helper.CaptchaInputHelper;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import com.puch.autopunchapp.core.ui.ThemedActivity;

public class CaptchaInputActivity extends ThemedActivity {

    private ImageView ivCaptcha;
    private EditText etCaptcha;
    private Button btnConfirm;
    private Button btnCancel;

    @Override
    protected boolean useDialogTheme() {
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_captcha_input);

        String base64Img = getIntent().getStringExtra("captcha_img");

        ivCaptcha = findViewById(R.id.iv_captcha);
        etCaptcha = findViewById(R.id.et_captcha);
        btnConfirm = findViewById(R.id.btn_confirm);
        btnCancel = findViewById(R.id.btn_cancel);

        if (base64Img != null && !base64Img.isEmpty()) {
            String pureBase64 = base64Img.contains(",")
                    ? base64Img.substring(base64Img.indexOf(",") + 1)
                    : base64Img;
            try {
                byte[] decoded = Base64.decode(pureBase64, Base64.DEFAULT);
                Bitmap bitmap = BitmapFactory.decodeByteArray(decoded, 0, decoded.length);
                if (bitmap != null) {
                    ivCaptcha.setImageBitmap(bitmap);
                }
            } catch (Exception e) {
                ivCaptcha.setImageResource(android.R.drawable.ic_menu_report_image);
            }
        }

        btnConfirm.setOnClickListener(v -> {
            String input = etCaptcha.getText().toString().trim();
            if (input.isEmpty()) {
                Toast.makeText(this, getString(R.string.please_input_captcha), Toast.LENGTH_SHORT).show();
                return;
            }
            CaptchaInputHelper.getInstance().submit(input);
            Toast.makeText(this, getString(R.string.captcha_submitted), Toast.LENGTH_SHORT).show();
            finish();
        });

        btnCancel.setOnClickListener(v -> {
            CaptchaInputHelper.getInstance().cancel();
            finish();
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                CaptchaInputHelper.getInstance().cancel();
                finish();
            }
        });
    }
}
