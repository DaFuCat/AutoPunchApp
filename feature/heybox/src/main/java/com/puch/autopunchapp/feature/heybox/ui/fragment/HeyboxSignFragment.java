package com.puch.autopunchapp.feature.heybox.ui.fragment;

import com.puch.autopunchapp.feature.heybox.R;
import com.puch.autopunchapp.core.base.BaseLogFragment;
import com.puch.autopunchapp.core.base.TaskResult;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.heybox.api.HeyboxApiClient;
import com.puch.autopunchapp.feature.heybox.config.HeyboxConstants;
import com.puch.autopunchapp.feature.heybox.manager.HeyboxLoginManager;
import com.puch.autopunchapp.feature.heybox.model.HeyboxUserInfo;
import com.puch.autopunchapp.feature.heybox.task.HeyboxSignTask;
import com.puch.autopunchapp.feature.heybox.ui.activity.HeyboxAccountActivity;
import com.puch.autopunchapp.feature.heybox.ui.activity.HeyboxSmsLoginActivity;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

public class HeyboxSignFragment extends BaseLogFragment {

    private Button btnSign;
    private Button btnShareTasks;
    private Button btnAllTasks;
    private Button btnAccountSettings;
    private Button btnSmsLogin;
    private LinearLayout llResults;

    // 用户面板视图
    private TextView tvUserName;
    private TextView tvUserLevel;
    private TextView btnRefreshInfo;
    private TextView tvHcoin;
    private TextView tvContinuousDays;
    private TextView tvExpValue;
    private ProgressBar progressExp;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_heybox, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initViews(view);
    }

    private void initViews(View view) {
        btnSign = view.findViewById(R.id.btn_sign);
        btnShareTasks = view.findViewById(R.id.btn_share_tasks);
        btnAllTasks = view.findViewById(R.id.btn_all_tasks);
        btnAccountSettings = view.findViewById(R.id.btn_account_settings);
        btnSmsLogin = view.findViewById(R.id.btn_sms_login);
        llResults = view.findViewById(R.id.ll_results);

        btnSign.setOnClickListener(v -> runSingleTask("sign"));
        btnShareTasks.setOnClickListener(v -> runSingleTask("share"));
        btnAllTasks.setOnClickListener(v -> runAllTasks());
        btnAccountSettings.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), HeyboxAccountActivity.class);
            startActivity(intent);
        });
        btnSmsLogin.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), HeyboxSmsLoginActivity.class);
            startActivity(intent);
        });

        initLogViewsIfEnabled(view, R.id.sv_logs, R.id.tv_logs, R.id.card_logs);

        // 初始化用户面板视图
        tvUserName = view.findViewById(R.id.tv_user_name);
        tvUserLevel = view.findViewById(R.id.tv_user_level);
        btnRefreshInfo = view.findViewById(R.id.btn_refresh_info);
        tvHcoin = view.findViewById(R.id.tv_hcoin);
        tvContinuousDays = view.findViewById(R.id.tv_continuous_days);
        tvExpValue = view.findViewById(R.id.tv_exp_value);
        progressExp = view.findViewById(R.id.progress_exp);

        btnRefreshInfo.setOnClickListener(v -> loadUserInfo());

        loadUserInfo();
    }

    private void loadUserInfo() {
        AppSettings settings = new AppSettings(requireContext());
        String cookie = settings.getHeyboxCookie();
        if (cookie == null || cookie.isEmpty()) {
            tvUserName.setText("未配置Cookie");
            return;
        }

        btnRefreshInfo.setEnabled(false);
        btnRefreshInfo.setText("刷新中...");

        new Thread(() -> {
            try {
                AppSettings s = new AppSettings(requireContext());
                HeyboxApiClient client = new HeyboxApiClient(s);
                HeyboxUserInfo userInfo = client.getUserInfo(cookie, s.getHeyboxId());
                if (userInfo != null) {
                    int days = client.getContinuousDays(cookie);
                    AppLogger.log("HeyboxSignFragment: 获取连续签到天数=" + days);
                    userInfo.continuousDays = days;
                }
                requireActivity().runOnUiThread(() -> {
                    if (userInfo == null) {
                        tvUserName.setText("获取失败");
                    } else {
                        updateUserInfoPanel(userInfo);
                    }
                    btnRefreshInfo.setEnabled(true);
                    btnRefreshInfo.setText("刷新");
                });
            } catch (Exception e) {
                requireActivity().runOnUiThread(() -> {
                    AppLogger.log("获取小黑盒用户信息失败: " + e.getMessage());
                    tvUserName.setText("获取失败");
                    btnRefreshInfo.setEnabled(true);
                    btnRefreshInfo.setText("刷新");
                });
            }
        }).start();
    }

    private void updateUserInfoPanel(HeyboxUserInfo info) {
        if (info == null) return;

        tvUserName.setText(info.username.isEmpty() ? "未知用户" : info.username);
        tvUserLevel.setText("LV" + info.level);
        tvHcoin.setText(String.valueOf(info.hCoin));
        tvContinuousDays.setText(info.continuousDays + "天");
        if (info.maxExp > 0) {
            int progress = Math.min(100, (int) ((long) info.exp * 100 / info.maxExp));
            progressExp.setProgress(progress);
            tvExpValue.setText(info.exp + "/" + info.maxExp);
        } else {
            progressExp.setProgress(0);
            tvExpValue.setText(info.exp + "/-");
        }
    }

    private boolean checkCookie() {
        if (!HeyboxLoginManager.isConfigured(requireContext())) {
            Toast.makeText(requireContext(), HeyboxConstants.LOG_COOKIE_MISSING_HINT, Toast.LENGTH_LONG).show();
            AppLogger.log("小黑盒: " + HeyboxConstants.LOG_COOKIE_MISSING + "，请前往账号信息页配置");
            return false;
        }
        return true;
    }

    private void setButtonsEnabled(boolean enabled) {
        btnSign.setEnabled(enabled);
        btnShareTasks.setEnabled(enabled);
        btnAllTasks.setEnabled(enabled);
        btnAccountSettings.setEnabled(enabled);
        btnSmsLogin.setEnabled(enabled);
    }

    private void runSingleTask(String taskType) {
        if (!checkCookie()) return;

        AppSettings settings = new AppSettings(requireContext());
        String cookie = settings.getHeyboxCookie();
        
        setButtonsEnabled(false);
        llResults.removeAllViews();
        
        new Thread(() -> {
            List<TaskRecord> records = new ArrayList<>();
            try {
                HeyboxApiClient client = new HeyboxApiClient(settings);
                switch (taskType) {
                    case "sign":
                        AppLogger.log(HeyboxConstants.LOG_SEPARATOR_SIGN);
                        if (client.isSignedToday(cookie)) {
                            records.add(new TaskRecord(HeyboxConstants.TASK_NAME_SIGN, true, HeyboxConstants.LOG_ALREADY_SIGNED));
                        } else {
                            boolean signSuccess = client.sign(cookie);
                            records.add(new TaskRecord(HeyboxConstants.TASK_NAME_SIGN, signSuccess, signSuccess ? "完成" : "失败"));
                        }
                        break;
                    case "share":
                        AppLogger.log(HeyboxConstants.LOG_SEPARATOR_SHARE);
                        boolean sharePost = client.shareEvent(cookie, "post");
                        boolean shareGame = client.shareEvent(cookie, "game");
                        boolean shareReview = client.shareEvent(cookie, "review");
                        records.add(new TaskRecord(HeyboxConstants.TASK_NAME_SHARE_POST, sharePost, sharePost ? "完成" : "失败"));
                        records.add(new TaskRecord(HeyboxConstants.TASK_NAME_SHARE_GAME, shareGame, shareGame ? "完成" : "失败"));
                        records.add(new TaskRecord(HeyboxConstants.TASK_NAME_SHARE_REVIEW, shareReview, shareReview ? "完成" : "失败"));
                        break;
                }
            } catch (Exception e) {
                AppLogger.log("任务执行异常: " + e.getMessage());
                records.add(new TaskRecord("任务", false, "异常: " + e.getMessage()));
            }
        
            requireActivity().runOnUiThread(() -> {
                displayResults(records);
                setButtonsEnabled(true);
                loadUserInfo();
            });
        }).start();
    }

    private void runAllTasks() {
        if (!checkCookie()) return;

        setButtonsEnabled(false);
        llResults.removeAllViews();

        new Thread(() -> {
            AppSettings settings = new AppSettings(requireContext());
            HeyboxSignTask task = new HeyboxSignTask(settings);
            task.execute();
            TaskResult result = task.getResult();

            List<TaskRecord> records = new ArrayList<>();
            records.add(new TaskRecord(HeyboxConstants.TASK_NAME_ALL, result != null && result.isSuccess(), result != null ? result.getMessage() : "未知"));

            requireActivity().runOnUiThread(() -> {
                displayResults(records);
                setButtonsEnabled(true);
                loadUserInfo();
            });
        }).start();
    }

    private void displayResults(List<TaskRecord> records) {
        llResults.removeAllViews();
        if (records.isEmpty()) {
            TextView tv = new TextView(requireContext());
            tv.setText(HeyboxConstants.TABLE_EMPTY_MESSAGE);
            tv.setTextSize(HeyboxConstants.TEXT_SIZE_EMPTY);
            tv.setPadding(0, HeyboxConstants.PADDING_EMPTY_VERTICAL, 0, HeyboxConstants.PADDING_EMPTY_VERTICAL);
            llResults.addView(tv);
            return;
        }

        addResultHeader();
        for (TaskRecord record : records) {
            addResultRow(record);
        }
    }

    private void addResultHeader() {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, HeyboxConstants.PADDING_ROW_VERTICAL, 0, HeyboxConstants.PADDING_ROW_VERTICAL);
        row.setBackgroundColor(HeyboxConstants.COLOR_HEADER_BG);

        TextView tvName = new TextView(requireContext());
        tvName.setText(HeyboxConstants.TABLE_HEADER_NAME);
        tvName.setTextSize(HeyboxConstants.TEXT_SIZE_HEADER);
        tvName.setTypeface(null, android.graphics.Typeface.BOLD);
        tvName.setTextColor(HeyboxConstants.COLOR_HEADER_TEXT);
        tvName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, HeyboxConstants.WEIGHT_COLUMN_NAME));
        tvName.setPadding(HeyboxConstants.PADDING_ROW_HORIZONTAL, 0, 0, 0);

        TextView tvStatus = new TextView(requireContext());
        tvStatus.setText(HeyboxConstants.TABLE_HEADER_STATUS);
        tvStatus.setTextSize(HeyboxConstants.TEXT_SIZE_HEADER);
        tvStatus.setTypeface(null, android.graphics.Typeface.BOLD);
        tvStatus.setTextColor(HeyboxConstants.COLOR_HEADER_TEXT);
        tvStatus.setGravity(Gravity.CENTER);
        tvStatus.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, HeyboxConstants.WEIGHT_COLUMN_STATUS));

        TextView tvMsg = new TextView(requireContext());
        tvMsg.setText(HeyboxConstants.TABLE_HEADER_MESSAGE);
        tvMsg.setTextSize(HeyboxConstants.TEXT_SIZE_HEADER);
        tvMsg.setTypeface(null, android.graphics.Typeface.BOLD);
        tvMsg.setTextColor(HeyboxConstants.COLOR_HEADER_TEXT);
        tvMsg.setGravity(Gravity.CENTER);
        tvMsg.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, HeyboxConstants.WEIGHT_COLUMN_MESSAGE));

        row.addView(tvName);
        row.addView(tvStatus);
        row.addView(tvMsg);
        llResults.addView(row);

        addDivider();
    }

    private void addResultRow(TaskRecord record) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, HeyboxConstants.PADDING_ROW_VERTICAL, 0, HeyboxConstants.PADDING_ROW_VERTICAL);

        TextView tvName = new TextView(requireContext());
        tvName.setText(record.taskName);
        tvName.setTextSize(HeyboxConstants.TEXT_SIZE_ROW);
        tvName.setTextColor(HeyboxConstants.COLOR_ROW_TEXT);
        tvName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, HeyboxConstants.WEIGHT_COLUMN_NAME));
        tvName.setPadding(HeyboxConstants.PADDING_ROW_HORIZONTAL, 0, 0, 0);

        TextView tvStatus = new TextView(requireContext());
        tvStatus.setText(record.success ? HeyboxConstants.TABLE_STATUS_SUCCESS : HeyboxConstants.TABLE_STATUS_FAILURE);
        tvStatus.setTextSize(HeyboxConstants.TEXT_SIZE_ROW);
        tvStatus.setTextColor(record.success ? HeyboxConstants.COLOR_STATUS_SUCCESS : HeyboxConstants.COLOR_STATUS_FAILURE);
        tvStatus.setGravity(Gravity.CENTER);
        tvStatus.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, HeyboxConstants.WEIGHT_COLUMN_STATUS));

        TextView tvMsg = new TextView(requireContext());
        tvMsg.setText(record.message);
        tvMsg.setTextSize(HeyboxConstants.TEXT_SIZE_ROW);
        tvMsg.setTextColor(HeyboxConstants.COLOR_MESSAGE_TEXT);
        tvMsg.setGravity(Gravity.CENTER);
        tvMsg.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, HeyboxConstants.WEIGHT_COLUMN_MESSAGE));

        row.addView(tvName);
        row.addView(tvStatus);
        row.addView(tvMsg);
        llResults.addView(row);

        addDivider();
    }

    private void addDivider() {
        View divider = new View(requireContext());
        divider.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, HeyboxConstants.DIVIDER_HEIGHT));
        divider.setBackgroundColor(HeyboxConstants.COLOR_DIVIDER);
        llResults.addView(divider);
    }

    /**
     * 任务记录内部类
     */
    private static class TaskRecord {
        final String taskName;
        final boolean success;
        final String message;

        TaskRecord(String taskName, boolean success, String message) {
            this.taskName = taskName;
            this.success = success;
            this.message = message;
        }
    }
}
