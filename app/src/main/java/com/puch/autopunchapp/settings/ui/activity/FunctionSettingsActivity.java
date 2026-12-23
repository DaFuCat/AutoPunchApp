package com.puch.autopunchapp.settings.ui.activity;

import com.puch.autopunchapp.R;
import com.puch.autopunchapp.core.base.AutoFeature;
import com.puch.autopunchapp.core.base.FeatureRegistry;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class FunctionSettingsActivity extends AppCompatActivity {

    private ViewGroup container;
    private final List<Switch> switchList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_function_settings);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("功能设置");
        }

        container = findViewById(R.id.container_feature_switches);
        buildFeatureSwitches();
    }

    private void buildFeatureSwitches() {
        List<AutoFeature> features = FeatureRegistry.getFeatures();
        for (int i = 0; i < features.size(); i++) {
            AutoFeature feature = features.get(i);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(16, 16, 16, 16);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);

            TextView label = new TextView(this);
            label.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            label.setText(feature.getFeatureTitle());
            label.setTextSize(16);
            label.setTextColor(getColor(com.puch.autopunchapp.core.R.color.text_primary));

            Switch sw = new Switch(this);
            sw.setChecked(feature.isEnabled(this));
            sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
                feature.setEnabled(this, isChecked);
                if (isChecked) {
                    feature.onModuleEnabled(this);
                } else {
                    feature.onModuleDisabled(this);
                }
            });

            row.addView(label);
            row.addView(sw);
            container.addView(row);
            switchList.add(sw);

            if (i < features.size() - 1) {
                View divider = new View(this);
                divider.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
                divider.setBackgroundColor(getColor(com.puch.autopunchapp.core.R.color.divider));
                int margin = (int) (16 * getResources().getDisplayMetrics().density);
                LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) divider.getLayoutParams();
                params.setMargins(margin, 0, margin, 0);
                divider.setLayoutParams(params);
                container.addView(divider);
            }
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
