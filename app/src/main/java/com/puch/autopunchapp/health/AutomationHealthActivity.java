package com.puch.autopunchapp.health;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;

import com.puch.autopunchapp.R;
import com.puch.autopunchapp.core.health.AutomationHealthStore;
import com.puch.autopunchapp.core.health.AutomationHealthStore.Snapshot;
import com.puch.autopunchapp.core.health.AutomationHealthStore.Status;
import com.puch.autopunchapp.core.permission.TaskPermissionHelper;
import com.puch.autopunchapp.core.theme.ThemeColors;
import com.puch.autopunchapp.core.ui.ThemedActivity;
import com.puch.autopunchapp.core.util.AlarmScheduler;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.bilibili.service.BilibiliForegroundService;
import com.puch.autopunchapp.feature.checkin.service.CheckInForegroundService;
import com.puch.autopunchapp.feature.heybox.service.HeyboxForegroundService;
import com.puch.autopunchapp.feature.tieba.service.TiebaForegroundService;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 自动化健康面板：展示真实预约时间与最近任务结果，检查并引导修复运行环境。
 */
public class AutomationHealthActivity extends ThemedActivity {

    private static final String TAG = "AutomationHealth";
    private static final long POLL_INTERVAL_MS = 700L;

    private TextView tvSummary;
    private Button btnRepairAll;
    private LinearLayout layoutEnvironment;
    private LinearLayout layoutTasks;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private ActivityResultLauncher<String> notificationPermissionLauncher;
    private ActivityResultLauncher<Intent> settingsLauncher;
    private int environmentIssueCount;
    private boolean repairFlowActive;
    private boolean repairStepInFlight;
    private String pendingSettingsStep;
    private final Set<String> repairAttempted = new HashSet<>();
    private long pollUntilUptime;

    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            boolean running = refreshTasks();
            if (running || SystemClock.uptimeMillis() < pollUntilUptime) {
                handler.postDelayed(this, POLL_INTERVAL_MS);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_automation_health);

        notificationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), granted -> {
                    repairStepInFlight = false;
                    AppLogger.log(TAG + ": 通知权限" + (granted ? "已开启" : "未开启"));
                    refreshAll();
                    continueRepairIfNeeded();
                });
        settingsLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    String step = pendingSettingsStep;
                    pendingSettingsStep = null;
                    repairStepInFlight = false;
                    if ("autostart".equals(step)) {
                        AutomationHealthStore.markAutoStartConfirmed(this);
                    }
                    if (TaskPermissionHelper.canScheduleExactAlarms(this)) {
                        AlarmScheduler.rescheduleEnabledTasks(this);
                    }
                    refreshAll();
                    continueRepairIfNeeded();
                });

        ImageButton btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());
        tvSummary = findViewById(R.id.tv_health_summary);
        btnRepairAll = findViewById(R.id.btn_repair_all);
        layoutEnvironment = findViewById(R.id.layout_environment);
        layoutTasks = findViewById(R.id.layout_tasks);
        btnRepairAll.setOnClickListener(v -> showRepairDialog());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (TaskPermissionHelper.canScheduleExactAlarms(this)) {
            AlarmScheduler.rescheduleEnabledTasks(this);
        }
        refreshAll();
        startPolling(1000L);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(pollRunnable);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }

    private void startPolling(long minimumMillis) {
        handler.removeCallbacks(pollRunnable);
        pollUntilUptime = Math.max(pollUntilUptime, SystemClock.uptimeMillis() + minimumMillis);
        handler.post(pollRunnable);
    }

    private void refreshAll() {
        refreshEnvironment();
        refreshTasks();
    }

    private void refreshEnvironment() {
        List<EnvironmentRow> rows = buildEnvironmentRows();
        layoutEnvironment.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (EnvironmentRow row : rows) {
            View item = inflater.inflate(R.layout.item_health_check, layoutEnvironment, false);
            TextView tvTitle = item.findViewById(R.id.tv_check_title);
            TextView tvStatus = item.findViewById(R.id.tv_check_status);
            TextView tvDetail = item.findViewById(R.id.tv_check_detail);
            Button btnAction = item.findViewById(R.id.btn_check_action);

            tvTitle.setText(row.title);
            tvStatus.setText(row.status);
            tvDetail.setText(row.detail);
            int statusColor;
            if (row.ok) {
                statusColor = ThemeColors.resolve(this, com.puch.autopunchapp.core.R.attr.themeAccent);
            } else if (row.warningOnly) {
                statusColor = ThemeColors.resolve(this, com.puch.autopunchapp.core.R.attr.themeWarningText);
            } else {
                statusColor = ThemeColors.resolve(this, com.puch.autopunchapp.core.R.attr.themeError);
            }
            tvStatus.setTextColor(statusColor);

            if (row.actionLabel == null) {
                btnAction.setVisibility(View.GONE);
            } else {
                btnAction.setVisibility(View.VISIBLE);
                btnAction.setText(row.actionLabel);
                btnAction.setOnClickListener(v -> handleEnvironmentAction(row.id));
            }
            layoutEnvironment.addView(item);
        }
        updateSummary();
    }

    private List<EnvironmentRow> buildEnvironmentRows() {
        List<EnvironmentRow> rows = new ArrayList<>();
        environmentIssueCount = 0;

        boolean exactAlarm = TaskPermissionHelper.canScheduleExactAlarms(this);
        rows.add(new EnvironmentRow("exact", getString(R.string.health_check_exact_title),
                getString(exactAlarm ? R.string.health_status_ok : R.string.health_status_issue),
                getString(exactAlarm ? R.string.health_check_exact_ok : R.string.health_check_exact_issue),
                exactAlarm ? null : getString(R.string.health_action_grant), exactAlarm, false));

        boolean notification = TaskPermissionHelper.hasNotificationPermission(this);
        rows.add(new EnvironmentRow("notification", getString(R.string.health_check_notification_title),
                getString(notification ? R.string.health_status_ok : R.string.health_status_issue),
                getString(notification ? R.string.health_check_notification_ok
                        : R.string.health_check_notification_issue),
                notification ? null : getString(R.string.health_action_grant), notification, false));

        boolean battery = AutomationEnvironmentHelper.isIgnoringBatteryOptimizations(this);
        rows.add(new EnvironmentRow("battery", getString(R.string.health_check_battery_title),
                getString(battery ? R.string.health_status_ok : R.string.health_status_issue),
                getString(battery ? R.string.health_check_battery_ok : R.string.health_check_battery_issue),
                battery ? null : getString(R.string.health_action_open), battery, false));

        if (AutomationEnvironmentHelper.requiresAutoStartCheck()) {
            String vendor = AutomationEnvironmentHelper.getManufacturerLabel();
            long confirmedAt = AutomationHealthStore.getAutoStartConfirmedAt(this);
            boolean confirmed = confirmedAt > 0;
            rows.add(new EnvironmentRow("autostart", getString(R.string.health_check_autostart_title),
                    getString(confirmed ? R.string.health_status_ok : R.string.health_status_confirm),
                    getString(confirmed ? R.string.health_check_autostart_vendor_ok
                                    : R.string.health_check_autostart_issue,
                            confirmed ? formatShortDateTime(confirmedAt) : vendor),
                    getString(R.string.health_action_confirm), confirmed, !confirmed));
        } else {
            rows.add(new EnvironmentRow("autostart", getString(R.string.health_check_autostart_title),
                    getString(R.string.health_status_ok),
                    getString(R.string.health_check_autostart_ok), null, true, false));
        }

        boolean bootConfigured = AutomationEnvironmentHelper.isBootRecoveryConfigured(this);
        AutomationHealthStore.BootRecovery boot = AutomationHealthStore.getLastBootRecovery(this);
        boolean bootFailed = bootConfigured && boot.getRecordedAt() > 0
                && boot.getStatus() == Status.FAILED;
        String bootDetail;
        if (!bootConfigured) {
            bootDetail = getString(R.string.health_check_boot_missing);
        } else if (boot.getRecordedAt() > 0) {
            String time = formatTimestamp(boot.getRecordedAt());
            if (boot.getStatus() == Status.FAILED) {
                bootDetail = getString(R.string.health_check_boot_last_failed, time, boot.getMessage());
            } else if (boot.getStatus() == Status.SUCCESS) {
                bootDetail = getString(R.string.health_check_boot_last_ok, time, boot.getMessage());
            } else {
                bootDetail = getString(R.string.health_check_boot_last_skip, time, boot.getMessage());
            }
        } else {
            bootDetail = getString(R.string.health_check_boot_ok);
        }
        boolean bootOk = bootConfigured && !bootFailed;
        rows.add(new EnvironmentRow("boot", getString(R.string.health_check_boot_title),
                getString(bootOk ? R.string.health_status_ok : R.string.health_status_issue),
                bootDetail,
                !bootConfigured ? getString(R.string.health_action_repair)
                        : (bootFailed ? getString(R.string.health_action_rearm) : null),
                bootOk, false));

        for (EnvironmentRow row : rows) {
            if (!row.ok) {
                environmentIssueCount++;
            }
        }
        return rows;
    }

    private void updateSummary() {
        int enabledTasks = countEnabledTasks(new AppSettings(this));
        if (environmentIssueCount == 0) {
            tvSummary.setText(enabledTasks > 0
                    ? getString(R.string.health_summary_ok, enabledTasks)
                    : getString(R.string.health_summary_ok_no_tasks));
            tvSummary.setTextColor(ThemeColors.resolve(this,
                    com.puch.autopunchapp.core.R.attr.themeAccent));
        } else {
            tvSummary.setText(enabledTasks > 0
                    ? getString(R.string.health_summary_issue, environmentIssueCount, enabledTasks)
                    : getString(R.string.health_summary_issue_no_tasks, environmentIssueCount));
            tvSummary.setTextColor(ThemeColors.resolve(this,
                    com.puch.autopunchapp.core.R.attr.themeError));
        }
        boolean canRepair = environmentIssueCount > 0 && !repairFlowActive;
        btnRepairAll.setEnabled(canRepair);
        if (repairFlowActive) {
            btnRepairAll.setText(R.string.health_repair_in_progress);
        } else {
            btnRepairAll.setText(environmentIssueCount > 0
                    ? R.string.health_repair_all : R.string.health_repair_all_ok);
        }
    }

    private void showRepairDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.health_repair_dialog_title)
                .setMessage(R.string.health_repair_dialog_message)
                .setPositiveButton(R.string.health_repair_start, (dialog, which) -> startRepairFlow())
                .setNegativeButton(R.string.health_common_cancel, null)
                .show();
    }

    private void startRepairFlow() {
        repairFlowActive = true;
        repairStepInFlight = false;
        repairAttempted.clear();
        pendingSettingsStep = null;
        if (!AutomationEnvironmentHelper.isBootRecoveryConfigured(this)) {
            boolean fixed = AutomationEnvironmentHelper.ensureBootRecoveryEnabled(this);
            Toast.makeText(this, fixed ? R.string.health_boot_reenabled
                    : R.string.health_boot_reenable_failed, Toast.LENGTH_SHORT).show();
        }
        refreshAll();
        continueRepairFlow();
    }

    private void continueRepairIfNeeded() {
        if (repairFlowActive) {
            handler.postDelayed(this::continueRepairFlow, 180L);
        }
    }

    private void continueRepairFlow() {
        if (!repairFlowActive || repairStepInFlight || isFinishing()) {
            return;
        }
        refreshEnvironment();

        if (!TaskPermissionHelper.hasNotificationPermission(this)
                && repairAttempted.add("notification")) {
            if (TaskPermissionHelper.needsNotificationRuntimePermission(this)) {
                repairStepInFlight = true;
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            } else {
                launchSettings(TaskPermissionHelper.buildNotificationSettingsIntent(this), "notification");
            }
            return;
        }
        if (!AutomationEnvironmentHelper.isIgnoringBatteryOptimizations(this)
                && repairAttempted.add("battery")) {
            launchSettings(AutomationEnvironmentHelper.buildBatteryOptimizationRequestIntent(this),
                    "battery");
            return;
        }
        if (!TaskPermissionHelper.canScheduleExactAlarms(this)
                && repairAttempted.add("exact")) {
            launchSettings(TaskPermissionHelper.buildExactAlarmSettingsIntent(this), "exact");
            return;
        }
        if (AutomationEnvironmentHelper.requiresAutoStartCheck()
                && AutomationHealthStore.getAutoStartConfirmedAt(this) == 0
                && repairAttempted.add("autostart")) {
            launchSettings(AutomationEnvironmentHelper.buildAutoStartSettingsIntent(this), "autostart");
            return;
        }
        finishRepairFlow();
    }

    private void finishRepairFlow() {
        repairFlowActive = false;
        repairStepInFlight = false;
        pendingSettingsStep = null;
        if (TaskPermissionHelper.canScheduleExactAlarms(this)) {
            AlarmScheduler.rescheduleEnabledTasks(this);
            AutomationHealthStore.BootRecovery boot = AutomationHealthStore.getLastBootRecovery(this);
            if (boot.getRecordedAt() > 0 && boot.getStatus() == Status.FAILED) {
                AutomationHealthStore.recordBootRecovery(this, Status.SKIPPED,
                        "已重新预约自动任务，等待下次开机验证");
            }
        }
        refreshAll();
        Toast.makeText(this, environmentIssueCount == 0
                        ? R.string.health_repair_done
                        : R.string.health_repair_done_remaining,
                Toast.LENGTH_LONG).show();
    }

    private void handleEnvironmentAction(String id) {
        switch (id) {
            case "exact":
                launchSettings(TaskPermissionHelper.buildExactAlarmSettingsIntent(this), "exact");
                break;
            case "notification":
                if (TaskPermissionHelper.needsNotificationRuntimePermission(this)) {
                    repairStepInFlight = true;
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                } else {
                    launchSettings(TaskPermissionHelper.buildNotificationSettingsIntent(this),
                            "notification");
                }
                break;
            case "battery":
                launchSettings(AutomationEnvironmentHelper.buildBatteryOptimizationRequestIntent(this),
                        "battery");
                break;
            case "autostart":
                launchSettings(AutomationEnvironmentHelper.buildAutoStartSettingsIntent(this),
                        "autostart");
                break;
            case "boot":
                boolean fixed = AutomationEnvironmentHelper.ensureBootRecoveryEnabled(this);
                Toast.makeText(this, fixed ? R.string.health_boot_reenabled
                        : R.string.health_boot_reenable_failed, Toast.LENGTH_SHORT).show();
                if (fixed && TaskPermissionHelper.canScheduleExactAlarms(this)) {
                    AlarmScheduler.rescheduleEnabledTasks(this);
                }
                refreshAll();
                break;
            case "boot_rearm":
                if (TaskPermissionHelper.canScheduleExactAlarms(this)) {
                    AlarmScheduler.rescheduleEnabledTasks(this);
                    AutomationHealthStore.recordBootRecovery(this, Status.SKIPPED,
                            "已重新预约自动任务，等待下次开机验证");
                    Toast.makeText(this, R.string.health_boot_rearmed, Toast.LENGTH_SHORT).show();
                }
                refreshAll();
                break;
            default:
                break;
        }
    }

    private void launchSettings(Intent intent, String step) {
        pendingSettingsStep = step;
        repairStepInFlight = true;
        try {
            settingsLauncher.launch(intent);
        } catch (RuntimeException e) {
            pendingSettingsStep = null;
            repairStepInFlight = false;
            AppLogger.log(TAG + ": 打开系统设置失败: " + e.getMessage());
            Toast.makeText(this, R.string.health_settings_unavailable, Toast.LENGTH_LONG).show();
            if (repairFlowActive) {
                handler.postDelayed(this::continueRepairFlow, 180L);
            }
        }
    }

    private List<TaskSpec> buildTaskSpecs() {
        List<TaskSpec> specs = new ArrayList<>();
        specs.add(new TaskSpec(AutomationHealthStore.TASK_CHECKIN_MORNING, R.string.health_task_morning));
        specs.add(new TaskSpec(AutomationHealthStore.TASK_CHECKIN_EVENING, R.string.health_task_evening));
        specs.add(new TaskSpec(AutomationHealthStore.TASK_CHECKIN_MAKEUP, R.string.health_task_makeup));
        specs.add(new TaskSpec(AutomationHealthStore.TASK_TIEBA, R.string.health_task_tieba));
        specs.add(new TaskSpec(AutomationHealthStore.TASK_BILIBILI, R.string.health_task_bilibili));
        specs.add(new TaskSpec(AutomationHealthStore.TASK_HEYBOX, R.string.health_task_heybox));
        return specs;
    }

    private int countEnabledTasks(AppSettings settings) {
        int enabled = 0;
        for (TaskSpec spec : buildTaskSpecs()) {
            if (isTaskEnabled(spec.id, settings)) {
                enabled++;
            }
        }
        return enabled;
    }

    private boolean isTaskEnabled(String taskId, AppSettings settings) {
        switch (taskId) {
            case AutomationHealthStore.TASK_CHECKIN_MORNING:
                return settings.isEnableCheckInModule() && settings.isEnableService()
                        && settings.isEnableMorning();
            case AutomationHealthStore.TASK_CHECKIN_EVENING:
                return settings.isEnableCheckInModule() && settings.isEnableService()
                        && settings.isEnableEvening();
            case AutomationHealthStore.TASK_CHECKIN_MAKEUP:
                return settings.isEnableCheckInModule() && settings.isEnableService()
                        && settings.isEnableEvening();
            case AutomationHealthStore.TASK_TIEBA:
                return settings.isEnableTiebaModule() && settings.isTiebaAutoTaskEnabled();
            case AutomationHealthStore.TASK_BILIBILI:
                return settings.isEnableBilibiliModule() && settings.isEnableBilibiliAuto();
            case AutomationHealthStore.TASK_HEYBOX:
                return settings.isEnableHeyboxModule() && settings.isEnableHeyboxAuto();
            default:
                return false;
        }
    }

    private boolean refreshTasks() {
        AppSettings settings = new AppSettings(this);
        LayoutInflater inflater = LayoutInflater.from(this);
        layoutTasks.removeAllViews();
        boolean anyRunning = false;

        for (TaskSpec spec : buildTaskSpecs()) {
            View item = inflater.inflate(R.layout.item_health_task, layoutTasks, false);
            TextView tvTitle = item.findViewById(R.id.tv_task_title);
            TextView tvEnabled = item.findViewById(R.id.tv_task_enabled);
            TextView tvNext = item.findViewById(R.id.tv_task_next);
            TextView tvLast = item.findViewById(R.id.tv_task_last);
            TextView tvDetail = item.findViewById(R.id.tv_task_detail);
            Button btnTest = item.findViewById(R.id.btn_task_test);

            String title = getString(spec.titleRes);
            tvTitle.setText(title);
            boolean enabled = isTaskEnabled(spec.id, settings);
            tvEnabled.setText(enabled ? R.string.health_task_enabled : R.string.health_task_disabled);
            tvEnabled.setTextColor(ThemeColors.resolve(this, enabled
                    ? com.puch.autopunchapp.core.R.attr.themeAccent
                    : com.puch.autopunchapp.core.R.attr.themeTextTertiary));

            bindNextRun(tvNext, spec.id, enabled);
            Snapshot snapshot = AutomationHealthStore.getSnapshot(this, spec.id);
            boolean running = snapshot.isRunning();
            anyRunning |= running;
            bindLastResult(tvLast, tvDetail, snapshot);

            if (AutomationHealthStore.TASK_CHECKIN_MAKEUP.equals(spec.id)) {
                btnTest.setVisibility(View.GONE);
            } else {
                btnTest.setVisibility(View.VISIBLE);
                btnTest.setEnabled(!running);
                btnTest.setText(running ? R.string.health_task_action_running
                        : R.string.health_task_action_test);
                btnTest.setOnClickListener(v -> confirmTest(spec, title));
            }
            layoutTasks.addView(item);
        }
        return anyRunning;
    }

    private void bindNextRun(TextView tvNext, String taskId, boolean enabled) {
        if (!enabled) {
            tvNext.setText(R.string.health_task_next_none);
            tvNext.setTextColor(ThemeColors.resolve(this,
                    com.puch.autopunchapp.core.R.attr.themeTextTertiary));
            return;
        }
        if (!TaskPermissionHelper.canScheduleExactAlarms(this)) {
            tvNext.setText(R.string.health_task_next_permission);
            tvNext.setTextColor(ThemeColors.resolve(this,
                    com.puch.autopunchapp.core.R.attr.themeError));
            return;
        }
        long triggerAt = nextTriggerFor(taskId);
        if (triggerAt <= System.currentTimeMillis()) {
            tvNext.setText(R.string.health_task_next_none);
            tvNext.setTextColor(ThemeColors.resolve(this,
                    com.puch.autopunchapp.core.R.attr.themeTextTertiary));
        } else {
            tvNext.setText(getString(R.string.health_task_next, formatTriggerTime(triggerAt)));
            tvNext.setTextColor(ThemeColors.resolve(this,
                    com.puch.autopunchapp.core.R.attr.themeTextPrimary));
        }
    }

    private long nextTriggerFor(String taskId) {
        switch (taskId) {
            case AutomationHealthStore.TASK_CHECKIN_MORNING:
                return AutomationHealthStore.getScheduled(this,
                        AutomationHealthStore.SCHEDULE_CHECKIN_MORNING);
            case AutomationHealthStore.TASK_CHECKIN_EVENING:
                return AutomationHealthStore.getScheduled(this,
                        AutomationHealthStore.SCHEDULE_CHECKIN_EVENING);
            case AutomationHealthStore.TASK_CHECKIN_MAKEUP:
                long now = System.currentTimeMillis();
                long earliest = Long.MAX_VALUE;
                for (String key : AutomationHealthStore.SCHEDULE_MAKEUP_KEYS) {
                    long value = AutomationHealthStore.getScheduled(this, key);
                    if (value > now && value < earliest) {
                        earliest = value;
                    }
                }
                return earliest == Long.MAX_VALUE ? 0L : earliest;
            case AutomationHealthStore.TASK_TIEBA:
                return AutomationHealthStore.getScheduled(this,
                        AutomationHealthStore.SCHEDULE_TIEBA);
            case AutomationHealthStore.TASK_BILIBILI:
                return AutomationHealthStore.getScheduled(this,
                        AutomationHealthStore.SCHEDULE_BILIBILI);
            case AutomationHealthStore.TASK_HEYBOX:
                return AutomationHealthStore.getScheduled(this,
                        AutomationHealthStore.SCHEDULE_HEYBOX);
            default:
                return 0L;
        }
    }

    private void bindLastResult(TextView tvLast, TextView tvDetail, Snapshot snapshot) {
        if (snapshot.getStatus() == Status.UNKNOWN || snapshot.getLastRunAt() <= 0) {
            tvLast.setText(R.string.health_task_last_none);
            tvDetail.setVisibility(View.GONE);
            return;
        }
        tvLast.setText(getString(R.string.health_task_last,
                getString(statusLabelRes(snapshot.getStatus())),
                formatTimestamp(snapshot.getLastRunAt()),
                getString(triggerLabelRes(snapshot.getTriggerSource()))));
        tvDetail.setVisibility(View.VISIBLE);
        switch (snapshot.getStatus()) {
            case RUNNING:
                tvDetail.setText(R.string.health_task_running);
                tvDetail.setTextColor(ThemeColors.resolve(this,
                        com.puch.autopunchapp.core.R.attr.themeAccent));
                break;
            case FAILED:
                String reason = snapshot.getFailureReason().isEmpty()
                        ? snapshot.getSummary() : snapshot.getFailureReason();
                tvDetail.setText(getString(R.string.health_task_detail_reason, reason));
                tvDetail.setTextColor(ThemeColors.resolve(this,
                        com.puch.autopunchapp.core.R.attr.themeError));
                break;
            case PARTIAL:
                String partialReason = snapshot.getFailureReason().isEmpty()
                        ? snapshot.getSummary() : snapshot.getFailureReason();
                tvDetail.setText(getString(R.string.health_task_detail_partial, partialReason));
                tvDetail.setTextColor(ThemeColors.resolve(this,
                        com.puch.autopunchapp.core.R.attr.themeWarningText));
                break;
            case SUCCESS:
            case SKIPPED:
                tvDetail.setText(getString(R.string.health_task_detail_result, snapshot.getSummary()));
                tvDetail.setTextColor(ThemeColors.resolve(this,
                        com.puch.autopunchapp.core.R.attr.themeTextSecondary));
                break;
            default:
                tvDetail.setVisibility(View.GONE);
                break;
        }
    }

    private void confirmTest(TaskSpec spec, String title) {
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.health_test_dialog_title, title))
                .setMessage(getString(R.string.health_test_dialog_message, title))
                .setPositiveButton(R.string.health_test_confirm, (dialog, which) -> triggerTest(spec))
                .setNegativeButton(R.string.health_common_cancel, null)
                .show();
    }

    private void triggerTest(TaskSpec spec) {
        Intent intent;
        switch (spec.id) {
            case AutomationHealthStore.TASK_CHECKIN_MORNING:
                intent = new Intent(this, CheckInForegroundService.class)
                        .setAction(CheckInForegroundService.ACTION_MORNING);
                break;
            case AutomationHealthStore.TASK_CHECKIN_EVENING:
                intent = new Intent(this, CheckInForegroundService.class)
                        .setAction(CheckInForegroundService.ACTION_EVENING);
                break;
            case AutomationHealthStore.TASK_TIEBA:
                intent = new Intent(this, TiebaForegroundService.class)
                        .setAction(TiebaForegroundService.ACTION_TIEBA_SIGN);
                break;
            case AutomationHealthStore.TASK_BILIBILI:
                intent = new Intent(this, BilibiliForegroundService.class)
                        .setAction(BilibiliForegroundService.ACTION_BILIBILI_SIGN);
                break;
            case AutomationHealthStore.TASK_HEYBOX:
                intent = new Intent(this, HeyboxForegroundService.class)
                        .setAction(HeyboxForegroundService.ACTION_HEYBOX_SIGN);
                break;
            default:
                return;
        }
        intent.putExtra(AutomationHealthStore.EXTRA_TEST_TRIGGER, true);
        try {
            ContextCompat.startForegroundService(this, intent);
            String title = getString(spec.titleRes);
            AppLogger.log(TAG + ": 健康面板测试触发 " + title);
            Toast.makeText(this, getString(R.string.health_test_started, title),
                    Toast.LENGTH_SHORT).show();
            startPolling(2500L);
        } catch (RuntimeException e) {
            AppLogger.log(TAG + ": 启动测试失败: " + e.getMessage());
            Toast.makeText(this, R.string.health_test_start_failed, Toast.LENGTH_LONG).show();
            startPolling(500L);
        }
    }

    private int statusLabelRes(Status status) {
        switch (status) {
            case SUCCESS:
                return R.string.health_status_success;
            case PARTIAL:
                return R.string.health_status_partial;
            case FAILED:
                return R.string.health_status_failed;
            case SKIPPED:
                return R.string.health_status_skipped;
            case RUNNING:
                return R.string.health_status_running;
            default:
                return R.string.health_task_last_none;
        }
    }

    private int triggerLabelRes(String triggerSource) {
        if (AutomationHealthStore.TRIGGER_TEST.equals(triggerSource)) {
            return R.string.health_trigger_test;
        }
        if (AutomationHealthStore.TRIGGER_AUTOMATIC.equals(triggerSource)) {
            return R.string.health_trigger_automatic;
        }
        return R.string.health_trigger_manual;
    }

    private String formatTriggerTime(long triggerAt) {
        Calendar target = Calendar.getInstance();
        target.setTimeInMillis(triggerAt);
        Calendar now = Calendar.getInstance();
        String time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(triggerAt));
        if (isSameDay(target, now)) {
            return "今天 " + time;
        }
        Calendar tomorrow = (Calendar) now.clone();
        tomorrow.add(Calendar.DAY_OF_YEAR, 1);
        if (isSameDay(target, tomorrow)) {
            return "明天 " + time;
        }
        return new SimpleDateFormat("MM月dd日 HH:mm", Locale.getDefault()).format(new Date(triggerAt));
    }

    private String formatTimestamp(long timestamp) {
        Calendar target = Calendar.getInstance();
        target.setTimeInMillis(timestamp);
        Calendar now = Calendar.getInstance();
        if (isSameDay(target, now)) {
            return "今天 " + new SimpleDateFormat("HH:mm", Locale.getDefault())
                    .format(new Date(timestamp));
        }
        Calendar yesterday = (Calendar) now.clone();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);
        if (isSameDay(target, yesterday)) {
            return "昨天 " + new SimpleDateFormat("HH:mm", Locale.getDefault())
                    .format(new Date(timestamp));
        }
        String pattern = target.get(Calendar.YEAR) == now.get(Calendar.YEAR)
                ? "MM-dd HH:mm" : "yyyy-MM-dd HH:mm";
        return new SimpleDateFormat(pattern, Locale.getDefault()).format(new Date(timestamp));
    }

    private String formatShortDateTime(long timestamp) {
        Calendar target = Calendar.getInstance();
        target.setTimeInMillis(timestamp);
        Calendar now = Calendar.getInstance();
        String pattern = target.get(Calendar.YEAR) == now.get(Calendar.YEAR)
                ? "MM-dd HH:mm" : "yyyy-MM-dd HH:mm";
        return new SimpleDateFormat(pattern, Locale.getDefault()).format(new Date(timestamp));
    }

    private static boolean isSameDay(Calendar left, Calendar right) {
        return left.get(Calendar.YEAR) == right.get(Calendar.YEAR)
                && left.get(Calendar.DAY_OF_YEAR) == right.get(Calendar.DAY_OF_YEAR);
    }

    private static final class EnvironmentRow {
        private final String id;
        private final String title;
        private final String status;
        private final String detail;
        private final String actionLabel;
        private final boolean ok;
        private final boolean warningOnly;

        private EnvironmentRow(String id, String title, String status, String detail,
                               String actionLabel, boolean ok, boolean warningOnly) {
            this.id = id;
            this.title = title;
            this.status = status;
            this.detail = detail;
            this.actionLabel = actionLabel;
            this.ok = ok;
            this.warningOnly = warningOnly;
        }
    }

    private static final class TaskSpec {
        private final String id;
        private final int titleRes;

        private TaskSpec(String id, int titleRes) {
            this.id = id;
            this.titleRes = titleRes;
        }
    }
}
