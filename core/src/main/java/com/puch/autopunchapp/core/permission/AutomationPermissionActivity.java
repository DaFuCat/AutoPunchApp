package com.puch.autopunchapp.core.permission;

import android.Manifest;
import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.puch.autopunchapp.core.ui.ThemedActivity;
import com.puch.autopunchapp.core.theme.ThemeColors;

import com.puch.autopunchapp.core.R;
import com.puch.autopunchapp.core.util.AlarmScheduler;
import com.puch.autopunchapp.core.util.AppLogger;

/**
 * 自动任务权限引导页：集中展示并申请精确闹钟、通知权限。
 */
public class AutomationPermissionActivity extends ThemedActivity {

    private static final String TAG = "AutomationPermissionActivity";
    private TextView tvSummary;
    private TextView tvExactStatus;
    private TextView tvNotificationStatus;
    private Button btnExactAlarm;
    private Button btnNotification;
    private ActivityResultLauncher<String> notificationPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_automation_permission);

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        notificationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), granted -> onNotificationPermissionResult());

        ImageButton btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());

        tvSummary = findViewById(R.id.tv_automation_summary);
        tvExactStatus = findViewById(R.id.tv_exact_alarm_status);
        tvNotificationStatus = findViewById(R.id.tv_notification_status);
        btnExactAlarm = findViewById(R.id.btn_exact_alarm);
        btnNotification = findViewById(R.id.btn_notification);

        btnExactAlarm.setOnClickListener(v -> {
            if (!TaskPermissionHelper.canScheduleExactAlarms(this)) {
                if (!TaskPermissionHelper.openExactAlarmSettings(this)) {
                    Toast.makeText(this, R.string.automation_permission_settings_unavailable,
                            Toast.LENGTH_LONG).show();
                }
            }
        });

        btnNotification.setOnClickListener(v -> {
            if (TaskPermissionHelper.hasNotificationPermission(this)) {
                return;
            }
            if (TaskPermissionHelper.needsNotificationRuntimePermission(this)) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            } else if (!TaskPermissionHelper.openNotificationSettings(this)) {
                Toast.makeText(this, R.string.automation_permission_settings_unavailable,
                        Toast.LENGTH_LONG).show();
            }
        });

        refreshPermissionState();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 从系统授权页返回后立即补预约；重复调用是幂等的。
        if (TaskPermissionHelper.canScheduleExactAlarms(this)) {
            AlarmScheduler.rescheduleEnabledTasks(this);
        }
        refreshPermissionState();
    }

    private void onNotificationPermissionResult() {
        refreshPermissionState();
        if (TaskPermissionHelper.hasNotificationPermission(this)) {
            AppLogger.log(TAG + ": 通知权限已开启");
            return;
        }
        AppLogger.log(TAG + ": 通知权限未开启");
        new AlertDialog.Builder(this)
                .setTitle(R.string.automation_permission_notification_denied_title)
                .setMessage(R.string.automation_permission_notification_denied_message)
                .setPositiveButton(R.string.automation_permission_action_open_settings, (dialog, which) ->
                        TaskPermissionHelper.openNotificationSettings(this))
                .setNegativeButton(R.string.automation_permission_dialog_negative, null)
                .show();
    }

    private void refreshPermissionState() {
        boolean exactAlarmGranted = TaskPermissionHelper.canScheduleExactAlarms(this);
        boolean notificationGranted = TaskPermissionHelper.hasNotificationPermission(this);
        int colorReady = ThemeColors.resolve(this, R.attr.themeAccent);
        int colorMissing = ThemeColors.resolve(this, R.attr.themeError);

        if (exactAlarmGranted && notificationGranted) {
            tvSummary.setText(R.string.automation_permission_summary_ready);
            tvSummary.setTextColor(colorReady);
        } else {
            tvSummary.setText(getString(R.string.automation_permission_summary_missing,
                    TaskPermissionHelper.getMissingPermissionText(this)));
            tvSummary.setTextColor(colorMissing);
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            tvExactStatus.setText(R.string.automation_permission_status_not_required);
            tvExactStatus.setTextColor(colorReady);
            btnExactAlarm.setText(R.string.automation_permission_action_no_need);
            btnExactAlarm.setEnabled(false);
        } else if (exactAlarmGranted) {
            tvExactStatus.setText(R.string.automation_permission_status_granted);
            tvExactStatus.setTextColor(colorReady);
            btnExactAlarm.setText(R.string.automation_permission_status_granted);
            btnExactAlarm.setEnabled(false);
        } else {
            tvExactStatus.setText(R.string.automation_permission_status_denied);
            tvExactStatus.setTextColor(colorMissing);
            btnExactAlarm.setText(R.string.automation_permission_action_grant);
            btnExactAlarm.setEnabled(true);
        }

        if (notificationGranted) {
            tvNotificationStatus.setText(R.string.automation_permission_status_notifications_on);
            tvNotificationStatus.setTextColor(colorReady);
            btnNotification.setText(R.string.automation_permission_status_notifications_on);
            btnNotification.setEnabled(false);
        } else {
            tvNotificationStatus.setText(R.string.automation_permission_status_notifications_off);
            tvNotificationStatus.setTextColor(colorMissing);
            btnNotification.setText(TaskPermissionHelper.needsNotificationRuntimePermission(this)
                    ? R.string.automation_permission_action_enable_notifications
                    : R.string.automation_permission_action_open_settings);
            btnNotification.setEnabled(true);
        }
    }
}
