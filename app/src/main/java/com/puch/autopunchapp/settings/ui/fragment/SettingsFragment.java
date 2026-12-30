package com.puch.autopunchapp.settings.ui.fragment;

import com.puch.autopunchapp.R;
import com.puch.autopunchapp.app.MainActivity;
import com.puch.autopunchapp.core.health.AutomationHealthStore;
import com.puch.autopunchapp.core.permission.TaskPermissionHelper;
import com.puch.autopunchapp.health.AutomationEnvironmentHelper;
import com.puch.autopunchapp.health.AutomationHealthActivity;
import com.puch.autopunchapp.core.theme.AppTheme;
import com.puch.autopunchapp.core.theme.ThemeColors;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.bilibili.ui.activity.BilibiliSettingsActivity;
import com.puch.autopunchapp.feature.checkin.ui.activity.CheckInSettingsActivity;
import com.puch.autopunchapp.settings.ui.activity.FunctionSettingsActivity;
import com.puch.autopunchapp.settings.ui.activity.LogActivity;
import com.puch.autopunchapp.feature.heybox.ui.activity.HeyboxSettingsActivity;
import com.puch.autopunchapp.feature.tieba.ui.activity.TiebaSettingsActivity;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.ImageView;
import android.widget.LinearLayout;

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
    private TextView tvThemeSummary;
    private View viewThemeCurrent;
    private LinearLayout layoutThemeOptions;
    private MaterialSwitch swShowLogPanel;
    private MaterialSwitch swReceivePreviewUpdates;
    private TextView tvUpdateChannelSummary;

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
        tvThemeSummary = view.findViewById(R.id.tv_theme_summary);
        viewThemeCurrent = view.findViewById(R.id.view_theme_current);
        layoutThemeOptions = view.findViewById(R.id.layout_theme_options);
        swReceivePreviewUpdates = view.findViewById(R.id.sw_receive_preview_updates);
        tvUpdateChannelSummary = view.findViewById(R.id.tv_update_channel_summary);

        AppSettings settings = new AppSettings(requireContext());
        swShowLogPanel.setChecked(settings.isShowLogPanel());
        boolean receivePreviewUpdates = settings.isReceivePreviewUpdates();
        swReceivePreviewUpdates.setChecked(receivePreviewUpdates);
        bindUpdateChannelSummary(receivePreviewUpdates);

        cardFunctionSettings.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), FunctionSettingsActivity.class);
            startActivity(intent);
        });

        cardAutomationPermissions.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AutomationHealthActivity.class)));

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

        swReceivePreviewUpdates.setOnCheckedChangeListener((buttonView, isChecked) -> {
            settings.setReceivePreviewUpdates(isChecked);
            bindUpdateChannelSummary(isChecked);
        });

        bindThemeOptions();
        refreshPermissionStatus();
    }

    private void bindUpdateChannelSummary(boolean receivePreviewUpdates) {
        tvUpdateChannelSummary.setText(receivePreviewUpdates
                ? R.string.update_channel_summary_preview
                : R.string.update_channel_summary_stable);
    }

    private void bindThemeOptions() {
        Context context = requireContext();
        AppTheme selected = AppTheme.fromId(new AppSettings(context).getThemeId());
        tvThemeSummary.setText(selected.getDisplayName() + " · " + selected.getModeLabel());
        viewThemeCurrent.setBackgroundTintList(ColorStateList.valueOf(
                ThemeColors.resolve(context, com.puch.autopunchapp.core.R.attr.themeAccent)));

        layoutThemeOptions.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(context);
        for (AppTheme theme : AppTheme.values()) {
            View item = inflater.inflate(R.layout.item_theme_swatch, layoutThemeOptions, false);
            View ring = item.findViewById(R.id.view_swatch_ring);
            View color = item.findViewById(R.id.view_swatch_color);
            ImageView check = item.findViewById(R.id.iv_swatch_check);
            TextView name = item.findViewById(R.id.tv_swatch_name);
            int swatchColor = context.getColor(theme.getSwatchColorResId());
            color.setBackgroundTintList(ColorStateList.valueOf(swatchColor));
            ring.setBackgroundTintList(ColorStateList.valueOf(swatchColor));
            check.setImageTintList(ColorStateList.valueOf(
                    context.getColor(theme.getSwatchCheckColorResId())));
            boolean isSelected = theme == selected;
            item.setSelected(isSelected);
            ring.setVisibility(isSelected ? View.VISIBLE : View.INVISIBLE);
            check.setVisibility(isSelected ? View.VISIBLE : View.INVISIBLE);
            name.setText(theme.getDisplayName());
            name.setTextColor(ThemeColors.resolve(context, isSelected
                    ? com.puch.autopunchapp.core.R.attr.themeAccentText
                    : com.puch.autopunchapp.core.R.attr.themeTextSecondary));
            item.setContentDescription(theme.getDisplayName() + "，" + theme.getModeLabel()
                    + (isSelected ? "，当前使用" : ""));
            item.setOnClickListener(v -> selectTheme(theme));
            layoutThemeOptions.addView(item);
        }
    }

    private void selectTheme(AppTheme theme) {
        AppSettings settings = new AppSettings(requireContext());
        if (theme.getId().equals(settings.getThemeId())) {
            return;
        }
        settings.setThemeId(theme.getId());
        Intent intent = new Intent(requireContext(), MainActivity.class);
        intent.putExtra(MainActivity.EXTRA_START_TAB, MainActivity.NAV_ID_SETTINGS);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(intent);
        requireActivity().finish();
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
        int issues = countEnvironmentIssues();
        if (issues == 0) {
            tvPermissionStatus.setText(R.string.health_settings_summary_ok);
            tvPermissionStatus.setTextColor(ThemeColors.resolve(requireContext(),
                    com.puch.autopunchapp.core.R.attr.themeAccent));
        } else {
            tvPermissionStatus.setText(getString(R.string.health_settings_summary_issue, issues));
            tvPermissionStatus.setTextColor(ThemeColors.resolve(requireContext(),
                    com.puch.autopunchapp.core.R.attr.themeError));
        }
    }

    private int countEnvironmentIssues() {
        Context context = requireContext();
        int issues = 0;
        if (!TaskPermissionHelper.canScheduleExactAlarms(context)) {
            issues++;
        }
        if (!TaskPermissionHelper.hasNotificationPermission(context)) {
            issues++;
        }
        if (!AutomationEnvironmentHelper.isIgnoringBatteryOptimizations(context)) {
            issues++;
        }
        if (AutomationEnvironmentHelper.requiresAutoStartCheck()
                && AutomationHealthStore.getAutoStartConfirmedAt(context) == 0) {
            issues++;
        }
        boolean bootConfigured = AutomationEnvironmentHelper.isBootRecoveryConfigured(context);
        AutomationHealthStore.BootRecovery boot = AutomationHealthStore.getLastBootRecovery(context);
        if (!bootConfigured || (boot.getRecordedAt() > 0
                && boot.getStatus() == AutomationHealthStore.Status.FAILED)) {
            issues++;
        }
        return issues;
    }
}
