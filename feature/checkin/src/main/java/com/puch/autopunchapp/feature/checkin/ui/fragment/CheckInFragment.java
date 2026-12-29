package com.puch.autopunchapp.feature.checkin.ui.fragment;

import com.puch.autopunchapp.core.base.BaseLogFragment;
import com.puch.autopunchapp.core.theme.ThemeColors;
import com.puch.autopunchapp.core.util.AlarmScheduler;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.core.util.LogExporter;
import com.puch.autopunchapp.feature.checkin.R;
import com.puch.autopunchapp.feature.checkin.manager.CheckInManager;
import com.puch.autopunchapp.feature.checkin.model.CheckInRecord;

import android.Manifest;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Calendar;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CheckInFragment extends BaseLogFragment {
    private static final int REQUEST_CODE_EXPORT_LOG = 100;
    private static final Pattern TIME_PATTERN = Pattern.compile("(\\d{2}:\\d{2})");

    private Button btnRefresh;
    private TextView btnCheckIn, tvClock, tvTodayStatus;
    private View layoutAutoStatus;
    private LinearLayout llRecords;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_check_in, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initViews(view);
    }

    @Override
    public void onResume() {
        super.onResume();
        updateAutoStatus();
        if (!isHidden()) {
            refreshRecords();
        }
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) {
            updateAutoStatus();
            refreshRecords();
        }
    }

    private void initViews(View view) {
        btnCheckIn = view.findViewById(R.id.btn_check_in);
        tvClock = view.findViewById(R.id.tv_checkin_clock);
        tvTodayStatus = view.findViewById(R.id.tv_today_status);
        layoutAutoStatus = view.findViewById(R.id.layout_auto_status);
        btnRefresh = view.findViewById(R.id.btn_refresh);
        View btnClearAuth = view.findViewById(R.id.btn_clear_auth);
        View btnExportLog = view.findViewById(R.id.btn_export_log);
        llRecords = view.findViewById(R.id.ll_records);

        btnCheckIn.setOnClickListener(v -> performManualCheckIn());
        btnRefresh.setOnClickListener(v -> refreshRecords());
        btnClearAuth.setOnClickListener(v -> clearAuthorization());
        btnExportLog.setOnClickListener(v -> exportLogs());

        updateAutoStatus();
        updateTodayStatus(false);
        initLogViewsIfEnabled(view, R.id.card_logs, R.id.layout_log_header);
        startClockUpdater(tvClock);
    }

    private void updateAutoStatus() {
        if (layoutAutoStatus == null || getContext() == null) {
            return;
        }
        layoutAutoStatus.setVisibility(AlarmScheduler.hasEnabledAutoTasks(requireContext())
                ? View.VISIBLE : View.GONE);
    }

    private void updateTodayStatus(boolean hasRecords) {
        if (tvTodayStatus == null || getContext() == null) {
            return;
        }
        tvTodayStatus.setBackgroundResource(hasRecords
                ? com.puch.autopunchapp.core.R.drawable.bg_mist_badge_success
                : com.puch.autopunchapp.core.R.drawable.bg_mist_badge_neutral);
        tvTodayStatus.setCompoundDrawablesRelativeWithIntrinsicBounds(
                hasRecords
                        ? com.puch.autopunchapp.core.R.drawable.ic_mist_check_small
                        : com.puch.autopunchapp.core.R.drawable.ic_mist_circle_small,
                0, 0, 0);
        tvTodayStatus.setText(hasRecords ? R.string.checkin_today_done : R.string.checkin_today_none);
        tvTodayStatus.setTextColor(ThemeColors.resolve(requireContext(), hasRecords
                ? com.puch.autopunchapp.core.R.attr.themeAccentText
                : com.puch.autopunchapp.core.R.attr.themeTextSecondary));
    }

    private void performManualCheckIn() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        boolean isMorning = hour < 12;
        String label = isMorning ? "上班" : "下班";
        AppLogger.log("点击手动打卡，当前时间 " + hour + " 点，执行" + label + "打卡");
        new Thread(() -> {
            CheckInManager manager = new CheckInManager(requireContext());
            boolean success = manager.performManualCheckIn(isMorning);
            requireActivity().runOnUiThread(() -> {
                Toast.makeText(requireContext(), getString(success ? R.string.checkin_success : R.string.checkin_failed, label), Toast.LENGTH_SHORT).show();
                refreshRecords();
            });
        }).start();
    }

    private void clearAuthorization() {
        AppSettings settings = new AppSettings(requireContext());
        settings.setAuthorization("");
        AppLogger.log("已清除登录状态");
        Toast.makeText(requireContext(), getString(R.string.login_state_cleared), Toast.LENGTH_SHORT).show();
    }

    private void exportLogs() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            if (requireContext().checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQUEST_CODE_EXPORT_LOG);
                return;
            }
        }
        doExport();
    }

    private void doExport() {
        String result = LogExporter.export(requireContext());
        if (result != null) {
            Toast.makeText(requireContext(), getString(R.string.log_export_success, result), Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(requireContext(), getString(R.string.log_export_failed_empty), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_EXPORT_LOG) {
            if (grantResults.length > 0 && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                doExport();
            } else {
                Toast.makeText(requireContext(), getString(R.string.storage_permission_required), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void refreshRecords() {
        AppLogger.log("正在刷新今日打卡记录...");
        new Thread(() -> {
            CheckInManager manager = new CheckInManager(requireContext());
            List<CheckInRecord> records = manager.fetchTodayRecords();
            if (!isAdded()) {
                return;
            }
            requireActivity().runOnUiThread(() -> {
                if (llRecords == null) {
                    return;
                }
                llRecords.removeAllViews();
                updateTodayStatus(!records.isEmpty());
                if (records.isEmpty()) {
                    AppLogger.log("今日暂无打卡记录");
                    addEmptyState();
                } else {
                    AppLogger.log("查询成功，今日打卡记录: " + records.size() + " 条");
                    for (int i = 0; i < records.size(); i++) {
                        addRecordRow(records.get(i), i == records.size() - 1);
                    }
                }
            });
        }).start();
    }

    private void addEmptyState() {
        View empty = LayoutInflater.from(requireContext()).inflate(
                com.puch.autopunchapp.core.R.layout.item_mist_empty_state, llRecords, false);
        ((TextView) empty.findViewById(com.puch.autopunchapp.core.R.id.tv_empty_title))
                .setText(R.string.checkin_empty_title);
        ((TextView) empty.findViewById(com.puch.autopunchapp.core.R.id.tv_empty_sub))
                .setText(R.string.checkin_empty_hint);
        llRecords.addView(empty);
    }

    private void addRecordRow(CheckInRecord record, boolean isLast) {
        View row = LayoutInflater.from(requireContext()).inflate(R.layout.item_checkin_record, llRecords, false);
        ((TextView) row.findViewById(R.id.tv_record_time)).setText(formatPunchTime(record.punchTime));

        TextView range = row.findViewById(R.id.tv_record_range);
        range.setText(record.inRange ? R.string.in_range : R.string.checkin_range_badge_out);
        range.setBackgroundResource(record.inRange
                ? com.puch.autopunchapp.core.R.drawable.bg_mist_mini_success
                : com.puch.autopunchapp.core.R.drawable.bg_mist_mini_danger);
        range.setTextColor(ThemeColors.resolve(requireContext(), record.inRange
                ? com.puch.autopunchapp.core.R.attr.themeAccentText
                : com.puch.autopunchapp.core.R.attr.themeErrorDeep));
        range.setCompoundDrawablesRelativeWithIntrinsicBounds(record.inRange
                ? com.puch.autopunchapp.core.R.drawable.ic_mist_check_small
                : com.puch.autopunchapp.core.R.drawable.ic_mist_warning_small, 0, 0, 0);

        TextView device = row.findViewById(R.id.tv_record_device);
        device.setText(record.commonDevice ? R.string.common_device_full : R.string.uncommon_device_full);
        device.setBackgroundResource(record.commonDevice
                ? com.puch.autopunchapp.core.R.drawable.bg_mist_mini_neutral
                : com.puch.autopunchapp.core.R.drawable.bg_mist_mini_danger);
        device.setTextColor(ThemeColors.resolve(requireContext(), record.commonDevice
                ? com.puch.autopunchapp.core.R.attr.themeTextSecondary
                : com.puch.autopunchapp.core.R.attr.themeErrorDeep));
        if (!record.commonDevice) {
            device.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    com.puch.autopunchapp.core.R.drawable.ic_mist_warning_small, 0, 0, 0);
        }

        row.findViewById(R.id.view_record_divider).setVisibility(isLast ? View.GONE : View.VISIBLE);
        llRecords.addView(row);
    }

    private String formatPunchTime(String raw) {
        if (raw == null) {
            return "--:--";
        }
        Matcher matcher = TIME_PATTERN.matcher(raw);
        return matcher.find() ? matcher.group(1) : raw;
    }
}
