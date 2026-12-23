package com.puch.autopunchapp.feature.bilibili.ui.fragment;

import com.puch.autopunchapp.feature.bilibili.R;
import com.puch.autopunchapp.core.base.BaseLogFragment;
import com.puch.autopunchapp.core.base.TaskResult;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.bilibili.api.BilibiliApiClient;
import com.puch.autopunchapp.feature.bilibili.config.BilibiliConstants;
import com.puch.autopunchapp.feature.bilibili.model.DailyRewardInfo;
import com.puch.autopunchapp.feature.bilibili.model.TaskRecord;
import com.puch.autopunchapp.feature.bilibili.model.UserInfo;
import com.puch.autopunchapp.feature.bilibili.service.BilibiliSignEngine;
import com.puch.autopunchapp.feature.bilibili.task.BilibiliDailyTask;
import com.puch.autopunchapp.feature.bilibili.task.BilibiliLiveTask;
import com.puch.autopunchapp.feature.bilibili.task.BilibiliMangaTask;
import com.puch.autopunchapp.feature.bilibili.task.BilibiliVipBigPointTask;
import com.puch.autopunchapp.feature.bilibili.task.BilibiliVipTask;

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

public class BilibiliSignFragment extends BaseLogFragment {

    private Button btnDailyTask;
    private Button btnLiveTask;
    private Button btnMangaTask;
    private Button btnVipTask;
    private Button btnBigPointTask;
    private Button btnAllTasks;
    private LinearLayout llResults;

    // 用户面板视图
    private TextView tvUserName;
    private TextView tvUserLevel;
    private TextView btnRefreshInfo;
    private ProgressBar pbExp;
    private TextView tvExp;
    private TextView tvCoins;
    private TextView tvBcoin;
    private TextView tvVipStatus;
    private TextView tvTaskLogin;
    private TextView tvTaskWatch;
    private TextView tvTaskCoin;
    private TextView tvTaskShare;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_bilibili, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initViews(view);
    }

    private void initViews(View view) {
        btnDailyTask = view.findViewById(R.id.btn_daily_task);
        btnLiveTask = view.findViewById(R.id.btn_live_task);
        btnMangaTask = view.findViewById(R.id.btn_manga_task);
        btnVipTask = view.findViewById(R.id.btn_vip_task);
        btnBigPointTask = view.findViewById(R.id.btn_bigpoint_task);
        btnAllTasks = view.findViewById(R.id.btn_all_tasks);
        llResults = view.findViewById(R.id.ll_results);

        btnDailyTask.setOnClickListener(v -> runSingleTask("daily"));
        btnLiveTask.setOnClickListener(v -> runSingleTask("live"));
        btnMangaTask.setOnClickListener(v -> runSingleTask("manga"));
        btnVipTask.setOnClickListener(v -> runSingleTask("vip"));
        btnBigPointTask.setOnClickListener(v -> runSingleTask("bigpoint"));
        btnAllTasks.setOnClickListener(v -> runAllTasks());

        initLogViewsIfEnabled(view, R.id.sv_logs, R.id.tv_logs, R.id.card_logs);

        // 初始化用户面板视图
        tvUserName = view.findViewById(R.id.tv_user_name);
        tvUserLevel = view.findViewById(R.id.tv_user_level);
        btnRefreshInfo = view.findViewById(R.id.btn_refresh_info);
        pbExp = view.findViewById(R.id.pb_exp);
        tvExp = view.findViewById(R.id.tv_exp);
        tvCoins = view.findViewById(R.id.tv_coins);
        tvBcoin = view.findViewById(R.id.tv_bcoin);
        tvVipStatus = view.findViewById(R.id.tv_vip_status);
        tvTaskLogin = view.findViewById(R.id.tv_task_login);
        tvTaskWatch = view.findViewById(R.id.tv_task_watch);
        tvTaskCoin = view.findViewById(R.id.tv_task_coin);
        tvTaskShare = view.findViewById(R.id.tv_task_share);

        btnRefreshInfo.setOnClickListener(v -> loadUserInfo());

        loadUserInfo();
    }

    private void loadUserInfo() {
        AppSettings settings = new AppSettings(requireContext());
        String cookie = settings.getBilibiliCookie();
        if (cookie == null || cookie.isEmpty()) {
            tvUserName.setText("未配置Cookie");
            return;
        }

        btnRefreshInfo.setEnabled(false);
        btnRefreshInfo.setText("刷新中...");

        new Thread(() -> {
            try {
                BilibiliApiClient client = new BilibiliApiClient();
                UserInfo userInfo = client.getUserInfo(cookie);
                DailyRewardInfo rewardInfo = client.getDailyRewardInfo(cookie);
                requireActivity().runOnUiThread(() -> {
                    updateUserInfoPanel(userInfo, rewardInfo);
                    btnRefreshInfo.setEnabled(true);
                    btnRefreshInfo.setText("刷新");
                });
            } catch (Exception e) {
                requireActivity().runOnUiThread(() -> {
                    AppLogger.log("获取B站用户信息失败: " + e.getMessage());
                    btnRefreshInfo.setEnabled(true);
                    btnRefreshInfo.setText("刷新");
                });
            }
        }).start();
    }

    private void updateUserInfoPanel(UserInfo info, DailyRewardInfo reward) {
        if (info == null) return;

        tvUserName.setText(info.uname.isEmpty() ? "未知用户" : info.uname);
        tvUserLevel.setText("LV" + info.level);
        tvCoins.setText(String.valueOf(info.coins));
        tvBcoin.setText(String.valueOf(info.bcoin));
        tvVipStatus.setText(info.getVipText());
        tvVipStatus.setTextColor(info.isVip() ? Color.parseColor("#FB7299") : Color.parseColor("#666666"));

        if (info.nextExp > 0) {
            pbExp.setProgress(info.getExpProgress());
            tvExp.setText("经验: " + info.currentExp + " / " + info.nextExp);
        } else if (info.level >= 6) {
            pbExp.setProgress(100);
            tvExp.setText("经验: " + info.currentExp + " (已满级)");
        } else {
            pbExp.setProgress(0);
            tvExp.setText("经验: - / -");
        }

        updateTaskStatus(tvTaskLogin, reward != null && reward.login);
        updateTaskStatus(tvTaskWatch, reward != null && reward.watch);
        updateTaskStatus(tvTaskCoin, reward != null && reward.coins);
        updateTaskStatus(tvTaskShare, reward != null && reward.share);
    }

    private void updateTaskStatus(TextView tv, boolean completed) {
        tv.setText(completed ? tv.getText().toString().replace("○ ", "✓ ") : tv.getText().toString().replace("✓ ", "○ "));
        if (!tv.getText().toString().startsWith("✓") && !tv.getText().toString().startsWith("○")) {
            tv.setText((completed ? "✓ " : "○ ") + tv.getText().toString());
        }
        tv.setTextColor(completed ? Color.parseColor("#4CAF50") : Color.parseColor("#999999"));
    }

    private boolean checkCookie() {
        AppSettings settings = new AppSettings(requireContext());
        String cookie = settings.getBilibiliCookie();
        if (cookie == null || cookie.isEmpty()) {
            Toast.makeText(requireContext(), BilibiliConstants.LOG_COOKIE_MISSING_HINT, Toast.LENGTH_LONG).show();
            AppLogger.log("B站助手: " + BilibiliConstants.LOG_COOKIE_MISSING + "，请在设置页配置");
            return false;
        }
        return true;
    }

    private void setButtonsEnabled(boolean enabled) {
        btnDailyTask.setEnabled(enabled);
        btnLiveTask.setEnabled(enabled);
        btnMangaTask.setEnabled(enabled);
        btnVipTask.setEnabled(enabled);
        btnBigPointTask.setEnabled(enabled);
        btnAllTasks.setEnabled(enabled);
    }

    private void runSingleTask(String taskType) {
        if (!checkCookie()) return;

        AppSettings settings = new AppSettings(requireContext());
        String cookie = settings.getBilibiliCookie();
        String chargeUpId = settings.getBilibiliChargeUpId();
        boolean enableCharge = settings.isEnableBilibiliCharge();

        setButtonsEnabled(false);
        llResults.removeAllViews();

        new Thread(() -> {
            List<TaskRecord> records = new ArrayList<>();
            try {
                switch (taskType) {
                    case "daily":
                        AppLogger.log(BilibiliConstants.LOG_SEPARATOR_DAILY);
                        BilibiliDailyTask dailyTask = new BilibiliDailyTask(cookie);
                        dailyTask.execute();
                        records.add(new TaskRecord(BilibiliConstants.TASK_NAME_DAILY, dailyTask.getResult() != null && dailyTask.getResult().isSuccess(), "完成"));
                        break;
                    case "live":
                        AppLogger.log(BilibiliConstants.LOG_SEPARATOR_LIVE);
                        BilibiliLiveTask liveTask = new BilibiliLiveTask(cookie);
                        liveTask.execute();
                        records.add(new TaskRecord(BilibiliConstants.TASK_NAME_LIVE, liveTask.getResult() != null && liveTask.getResult().isSuccess(), "完成"));
                        break;
                    case "manga":
                        AppLogger.log(BilibiliConstants.LOG_SEPARATOR_MANGA);
                        BilibiliMangaTask mangaTask = new BilibiliMangaTask(cookie);
                        mangaTask.execute();
                        records.add(new TaskRecord(BilibiliConstants.TASK_NAME_MANGA, mangaTask.getResult() != null && mangaTask.getResult().isSuccess(), "完成"));
                        break;
                    case "vip":
                        AppLogger.log(BilibiliConstants.LOG_SEPARATOR_VIP);
                        BilibiliVipTask vipTask = new BilibiliVipTask(cookie, chargeUpId, enableCharge, false);
                        vipTask.execute();
                        records.add(new TaskRecord(BilibiliConstants.TASK_NAME_VIP, vipTask.getResult() != null && vipTask.getResult().isSuccess(), "完成"));
                        break;
                    case "bigpoint":
                        AppLogger.log(BilibiliConstants.LOG_SEPARATOR_BIG_POINT);
                        BilibiliVipBigPointTask bigPointTask = new BilibiliVipBigPointTask(cookie);
                        bigPointTask.execute();
                        records.add(new TaskRecord(BilibiliConstants.TASK_NAME_BIG_POINT, bigPointTask.getResult() != null && bigPointTask.getResult().isSuccess(), "完成"));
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

        AppSettings settings = new AppSettings(requireContext());
        String cookie = settings.getBilibiliCookie();
        String chargeUpId = settings.getBilibiliChargeUpId();
        boolean enableCharge = settings.isEnableBilibiliCharge();

        setButtonsEnabled(false);
        llResults.removeAllViews();

        new Thread(() -> {
            BilibiliSignEngine engine = new BilibiliSignEngine(cookie, chargeUpId, enableCharge, false, settings);
            List<TaskRecord> records = engine.executeAll();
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
            tv.setText(BilibiliConstants.TABLE_EMPTY_MESSAGE);
            tv.setTextSize(BilibiliConstants.TEXT_SIZE_EMPTY);
            tv.setPadding(0, BilibiliConstants.PADDING_EMPTY_VERTICAL, 0, BilibiliConstants.PADDING_EMPTY_VERTICAL);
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
        row.setPadding(0, BilibiliConstants.PADDING_ROW_VERTICAL, 0, BilibiliConstants.PADDING_ROW_VERTICAL);
        row.setBackgroundColor(BilibiliConstants.COLOR_HEADER_BG);

        TextView tvName = new TextView(requireContext());
        tvName.setText(BilibiliConstants.TABLE_HEADER_NAME);
        tvName.setTextSize(BilibiliConstants.TEXT_SIZE_HEADER);
        tvName.setTypeface(null, android.graphics.Typeface.BOLD);
        tvName.setTextColor(BilibiliConstants.COLOR_HEADER_TEXT);
        tvName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, BilibiliConstants.WEIGHT_COLUMN_NAME));
        tvName.setPadding(BilibiliConstants.PADDING_ROW_HORIZONTAL, 0, 0, 0);

        TextView tvStatus = new TextView(requireContext());
        tvStatus.setText(BilibiliConstants.TABLE_HEADER_STATUS);
        tvStatus.setTextSize(BilibiliConstants.TEXT_SIZE_HEADER);
        tvStatus.setTypeface(null, android.graphics.Typeface.BOLD);
        tvStatus.setTextColor(BilibiliConstants.COLOR_HEADER_TEXT);
        tvStatus.setGravity(Gravity.CENTER);
        tvStatus.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, BilibiliConstants.WEIGHT_COLUMN_STATUS));

        TextView tvMsg = new TextView(requireContext());
        tvMsg.setText(BilibiliConstants.TABLE_HEADER_MESSAGE);
        tvMsg.setTextSize(BilibiliConstants.TEXT_SIZE_HEADER);
        tvMsg.setTypeface(null, android.graphics.Typeface.BOLD);
        tvMsg.setTextColor(BilibiliConstants.COLOR_HEADER_TEXT);
        tvMsg.setGravity(Gravity.CENTER);
        tvMsg.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, BilibiliConstants.WEIGHT_COLUMN_MESSAGE));

        row.addView(tvName);
        row.addView(tvStatus);
        row.addView(tvMsg);
        llResults.addView(row);

        addDivider();
    }

    private void addResultRow(TaskRecord record) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, BilibiliConstants.PADDING_ROW_VERTICAL, 0, BilibiliConstants.PADDING_ROW_VERTICAL);

        TextView tvName = new TextView(requireContext());
        tvName.setText(record.taskName);
        tvName.setTextSize(BilibiliConstants.TEXT_SIZE_ROW);
        tvName.setTextColor(BilibiliConstants.COLOR_ROW_TEXT);
        tvName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, BilibiliConstants.WEIGHT_COLUMN_NAME));
        tvName.setPadding(BilibiliConstants.PADDING_ROW_HORIZONTAL, 0, 0, 0);

        TextView tvStatus = new TextView(requireContext());
        tvStatus.setText(record.success ? BilibiliConstants.TABLE_STATUS_SUCCESS : BilibiliConstants.TABLE_STATUS_FAILURE);
        tvStatus.setTextSize(BilibiliConstants.TEXT_SIZE_ROW);
        tvStatus.setTextColor(record.success ? BilibiliConstants.COLOR_STATUS_SUCCESS : BilibiliConstants.COLOR_STATUS_FAILURE);
        tvStatus.setGravity(Gravity.CENTER);
        tvStatus.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, BilibiliConstants.WEIGHT_COLUMN_STATUS));

        TextView tvMsg = new TextView(requireContext());
        tvMsg.setText(record.message);
        tvMsg.setTextSize(BilibiliConstants.TEXT_SIZE_ROW);
        tvMsg.setTextColor(BilibiliConstants.COLOR_MESSAGE_TEXT);
        tvMsg.setGravity(Gravity.CENTER);
        tvMsg.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, BilibiliConstants.WEIGHT_COLUMN_MESSAGE));

        row.addView(tvName);
        row.addView(tvStatus);
        row.addView(tvMsg);
        llResults.addView(row);

        addDivider();
    }

    private void addDivider() {
        View divider = new View(requireContext());
        divider.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, BilibiliConstants.DIVIDER_HEIGHT));
        divider.setBackgroundColor(BilibiliConstants.COLOR_DIVIDER);
        llResults.addView(divider);
    }
}
