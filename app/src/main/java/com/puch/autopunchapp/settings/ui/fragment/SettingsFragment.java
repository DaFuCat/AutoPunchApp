package com.puch.autopunchapp.settings.ui.fragment;

import com.puch.autopunchapp.R;
import com.puch.autopunchapp.core.permission.AutomationPermissionActivity;
import com.puch.autopunchapp.core.permission.TaskPermissionHelper;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.bilibili.ui.activity.BilibiliSettingsActivity;
import com.puch.autopunchapp.feature.checkin.ui.activity.CheckInSettingsActivity;
import com.puch.autopunchapp.settings.ui.activity.FunctionSettingsActivity;
import com.puch.autopunchapp.settings.ui.activity.LogActivity;
import com.puch.autopunchapp.feature.heybox.ui.activity.HeyboxSettingsActivity;
import com.puch.autopunchapp.feature.tieba.ui.activity.TiebaSettingsActivity;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.materialswitch.MaterialSwitch;

public class SettingsFragment extends Fragment {

    private View cardFunctionSettings;
    private View cardCheckInSettings;
    private View cardTiebaSettings;
    private View cardBilibiliSettings;
    private View cardHeyboxSettings;
    private View cardViewLogs;
    private View cardAutomationPermissions;
    private TextView tvPermissionStatus;
    private MaterialSwitch swShowLogPanel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        cardFunctionSettings = view.findViewById(R.id.card_function_settings);
        cardCheckInSettings = view.findViewById(R.id.card_check_in_settings);
        cardTiebaSettings = view.findViewById(R.id.card_tieba_settings);
        cardBilibiliSettings = view.findViewById(R.id.card_bilibili_settings);
        cardHeyboxSettings = view.findViewById(R.id.card_heybox_settings);
        cardViewLogs = view.findViewById(R.id.card_view_logs);
        cardAutomationPermissions = view.findViewById(R.id.card_automation_permissions);
        tvPermissionStatus = view.findViewById(R.id.tv_permission_status);
        swShowLogPanel = view.findViewById(R.id.sw_show_log_panel);

        AppSettings settings = new AppSettings(requireContext());
        swShowLogPanel.setChecked(settings.isShowLogPanel());

        cardFunctionSettings.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), FunctionSettingsActivity.class);
            startActivity(intent);
        });

        cardAutomationPermissions.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AutomationPermissionActivity.class)));

        cardCheckInSettings.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), CheckInSettingsActivity.class);
            startActivity(intent);
        });

        cardTiebaSettings.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), TiebaSettingsActivity.class);
            startActivity(intent);
        });

        cardBilibiliSettings.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), BilibiliSettingsActivity.class);
            startActivity(intent);
        });

        cardHeyboxSettings.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), HeyboxSettingsActivity.class);
            startActivity(intent);
        });

        cardViewLogs.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), LogActivity.class);
            startActivity(intent);
        });

        swShowLogPanel.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settings.setShowLogPanel(isChecked);
        });

        refreshPermissionStatus();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshPermissionStatus();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) {
            refreshPermissionStatus();
        }
    }

    private void refreshPermissionStatus() {
        if (tvPermissionStatus == null || getContext() == null) {
            return;
        }
        if (TaskPermissionHelper.areAllPermissionsGranted(requireContext())) {
            tvPermissionStatus.setText(R.string.automation_permissions_status_ready);
            tvPermissionStatus.setTextColor(Color.parseColor("#2E7D32"));
        } else {
            tvPermissionStatus.setText(getString(R.string.automation_permissions_status_missing,
                    TaskPermissionHelper.getMissingPermissionText(requireContext())));
            tvPermissionStatus.setTextColor(Color.parseColor("#D32F2F"));
        }
    }
}
