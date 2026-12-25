package com.puch.autopunchapp.settings.ui.activity;

import com.puch.autopunchapp.R;
import com.puch.autopunchapp.core.base.AutoFeature;
import com.puch.autopunchapp.core.base.FeatureRegistry;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.ArrayList;
import java.util.List;

public class FunctionSettingsActivity extends AppCompatActivity {

    private static final int ICON_SIZE_DP = 36;
    private static final int ICON_PADDING_DP = 8;

    private final List<MaterialSwitch> switchList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_function_settings);

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        ImageButton btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());

        ViewGroup container = findViewById(R.id.container_feature_switches);
        buildFeatureSwitches(container);
    }

    private void buildFeatureSwitches(ViewGroup container) {
        List<AutoFeature> features = FeatureRegistry.getFeatures();
        float density = getResources().getDisplayMetrics().density;

        for (int i = 0; i < features.size(); i++) {
            AutoFeature feature = features.get(i);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding((int) (20 * density), (int) (16 * density), (int) (16 * density), (int) (16 * density));
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);

            // Icon
            ImageView iconView = new ImageView(this);
            int iconSize = (int) (ICON_SIZE_DP * density);
            int iconPadding = (int) (ICON_PADDING_DP * density);
            LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(iconSize, iconSize);
            iconParams.setMarginEnd((int) (16 * density));
            iconView.setLayoutParams(iconParams);
            iconView.setPadding(iconPadding, iconPadding, iconPadding, iconPadding);
            iconView.setImageResource(feature.getNavIconResId());
            iconView.setColorFilter(getFeatureIconColor(feature.getFeatureId()));
            iconView.setBackgroundResource(R.drawable.bg_feature_icon);
            iconView.setClipToOutline(true);

            // Label
            TextView label = new TextView(this);
            label.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            label.setText(feature.getFeatureTitle());
            label.setTextSize(16);
            label.setTextColor(getColor(com.puch.autopunchapp.core.R.color.text_primary));

            // Switch
            MaterialSwitch sw = new MaterialSwitch(this);
            sw.setChecked(feature.isEnabled(this));
            setupSwitchColors(sw);
            sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
                feature.setEnabled(this, isChecked);
                if (isChecked) {
                    feature.onModuleEnabled(this);
                } else {
                    feature.onModuleDisabled(this);
                }
            });

            row.addView(iconView);
            row.addView(label);
            row.addView(sw);
            container.addView(row);
            switchList.add(sw);

            if (i < features.size() - 1) {
                View divider = new View(this);
                divider.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
                divider.setBackgroundColor(getColor(com.puch.autopunchapp.core.R.color.divider));
                int margin = (int) (20 * density);
                LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) divider.getLayoutParams();
                params.setMargins(margin, 0, margin, 0);
                divider.setLayoutParams(params);
                container.addView(divider);
            }
        }
    }

    private int getFeatureIconColor(String featureId) {
        switch (featureId) {
            case "checkin":
                return Color.parseColor("#FFA726");
            case "tieba":
                return Color.parseColor("#42A5F5");
            case "bilibili":
                return Color.parseColor("#EC407A");
            case "heybox":
                return Color.parseColor("#66BB6A");
            default:
                return Color.parseColor("#999999");
        }
    }

    private void setupSwitchColors(MaterialSwitch sw) {
        int[][] states = new int[][] {
            new int[] { android.R.attr.state_checked },
            new int[] {}
        };
        int[] trackColors = new int[] {
            Color.parseColor("#34C759"),
            Color.parseColor("#E5E5EA")
        };
        int[] thumbColors = new int[] {
            Color.WHITE,
            Color.WHITE
        };
        sw.setTrackTintList(new ColorStateList(states, trackColors));
        sw.setThumbTintList(new ColorStateList(states, thumbColors));
    }
}
