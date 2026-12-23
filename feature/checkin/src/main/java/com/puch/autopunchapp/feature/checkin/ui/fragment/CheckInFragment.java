package com.puch.autopunchapp.feature.checkin.ui.fragment;

import com.puch.autopunchapp.feature.checkin.R;
import com.puch.autopunchapp.core.base.BaseLogFragment;
import com.puch.autopunchapp.feature.checkin.manager.CheckInManager;
import com.puch.autopunchapp.feature.checkin.model.CheckInRecord;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.core.util.LogExporter;

import android.Manifest;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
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

public class CheckInFragment extends BaseLogFragment {
    private static final int REQUEST_CODE_EXPORT_LOG = 100;

    private Button btnRefresh, btnClearAuth;
    private TextView btnCheckIn;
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
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) {
            refreshRecords();
        }
    }

    private void initViews(View view) {
        btnCheckIn = view.findViewById(R.id.btn_check_in);
        btnRefresh = view.findViewById(R.id.btn_refresh);
        btnClearAuth = view.findViewById(R.id.btn_clear_auth);
        Button btnExportLog = view.findViewById(R.id.btn_export_log);
        llRecords = view.findViewById(R.id.ll_records);

        btnCheckIn.setOnClickListener(v -> performManualCheckIn());
        btnRefresh.setOnClickListener(v -> refreshRecords());
        btnClearAuth.setOnClickListener(v -> clearAuthorization());
        btnExportLog.setOnClickListener(v -> exportLogs());

        initLogViewsIfEnabled(view, R.id.sv_logs, R.id.tv_logs, R.id.card_logs);
        startTimeUpdater(btnCheckIn, getString(R.string.manual_checkin));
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
            requireActivity().runOnUiThread(() -> {
                llRecords.removeAllViews();
                if (records.isEmpty()) {
                    AppLogger.log("今日暂无打卡记录");
                    TextView tv = new TextView(requireContext());
                    tv.setText(R.string.no_checkin_records_today);
                    tv.setTextSize(14);
                    tv.setPadding(0, 8, 0, 8);
                    llRecords.addView(tv);
                } else {
                    AppLogger.log("查询成功，今日打卡记录: " + records.size() + " 条");
                    addTableHeader();
                    for (CheckInRecord record : records) {
                        addTableRow(record);
                    }
                }
            });
        }).start();
    }

    private void addTableHeader() {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, 10, 0, 10);
        row.setBackgroundColor(Color.parseColor("#E8F0FE"));

        TextView tvTime = new TextView(requireContext());
        tvTime.setText(R.string.checkin_time_header);
        tvTime.setTextSize(13);
        tvTime.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTime.setTextColor(Color.parseColor("#2E5AAC"));
        tvTime.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2));
        tvTime.setPadding(8, 0, 0, 0);

        TextView tvLocation = new TextView(requireContext());
        tvLocation.setText(R.string.checkin_location_header);
        tvLocation.setTextSize(13);
        tvLocation.setTypeface(null, android.graphics.Typeface.BOLD);
        tvLocation.setTextColor(Color.parseColor("#2E5AAC"));
        tvLocation.setGravity(Gravity.CENTER);
        tvLocation.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        TextView tvDevice = new TextView(requireContext());
        tvDevice.setText(R.string.checkin_device_header);
        tvDevice.setTextSize(13);
        tvDevice.setTypeface(null, android.graphics.Typeface.BOLD);
        tvDevice.setTextColor(Color.parseColor("#2E5AAC"));
        tvDevice.setGravity(Gravity.CENTER);
        tvDevice.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        row.addView(tvTime);
        row.addView(tvLocation);
        row.addView(tvDevice);
        llRecords.addView(row);

        addDivider();
    }

    private void addTableRow(CheckInRecord record) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, 10, 0, 10);

        TextView tvTime = new TextView(requireContext());
        tvTime.setText(record.punchTime);
        tvTime.setTextSize(13);
        tvTime.setTextColor(Color.parseColor("#4A90E2"));
        tvTime.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2));
        tvTime.setPadding(8, 0, 0, 0);

        String rangeText = record.inRange ? getString(R.string.in_range) : getString(R.string.out_of_range);
        int rangeColor = record.inRange ? Color.parseColor("#4A90E2") : Color.parseColor("#E53935");
        TextView tvLocation = new TextView(requireContext());
        tvLocation.setText(rangeText);
        tvLocation.setTextSize(13);
        tvLocation.setTextColor(rangeColor);
        tvLocation.setGravity(Gravity.CENTER);
        tvLocation.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        String deviceText = record.commonDevice ? getString(R.string.common_device) : getString(R.string.uncommon_device);
        int deviceColor = record.commonDevice ? Color.parseColor("#4A90E2") : Color.parseColor("#E53935");
        TextView tvDevice = new TextView(requireContext());
        tvDevice.setText(deviceText);
        tvDevice.setTextSize(13);
        tvDevice.setTextColor(deviceColor);
        tvDevice.setGravity(Gravity.CENTER);
        tvDevice.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        row.addView(tvTime);
        row.addView(tvLocation);
        row.addView(tvDevice);
        llRecords.addView(row);

        addDivider();
    }

    private void addDivider() {
        View divider = new View(requireContext());
        divider.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
        divider.setBackgroundColor(Color.parseColor("#EEEEEE"));
        llRecords.addView(divider);
    }

}
