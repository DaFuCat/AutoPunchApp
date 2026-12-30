package com.puch.autopunchapp.feature.bilibili.ui.fragment;

import com.puch.autopunchapp.core.base.BaseLogFragment;
import com.puch.autopunchapp.core.base.TaskResult;
import com.puch.autopunchapp.core.theme.ThemeColors;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.bilibili.R;
import com.puch.autopunchapp.feature.bilibili.api.BilibiliApiClient;
import com.puch.autopunchapp.feature.bilibili.config.BilibiliConstants;
import com.puch.autopunchapp.feature.bilibili.model.DailyRewardInfo;
import com.puch.autopunchapp.feature.bilibili.model.TaskRecord;
import com.puch.autopunchapp.feature.bilibili.model.UserInfo;
import com.puch.autopunchapp.feature.bilibili.service.BilibiliSignEngine;
import com.puch.autopunchapp.feature.bilibili.task.BilibiliDailyTask;
import com.puch.autopunchapp.feature.bilibili.task.BilibiliLiveTask;
import com.puch.autopunchapp.feature.bilibili.task.BilibiliMangaTask;
import com.puch.autopunchapp.feature.bilibili.task.BilibiliSignTask;
import com.puch.autopunchapp.feature.bilibili.task.BilibiliVipBigPointTask;
import com.puch.autopunchapp.feature.bilibili.task.BilibiliVipTask;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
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
    private TextView tvResultsBadge, tvResultsMeta;

    private TextView tvAvatar;
    private TextView tvUserName;
    private TextView tvUserLevel;
    private TextView btnRefreshInfo;
    private ProgressBar pbExp;
    private TextView tvExp;
    private TextView tvCoins;
    private TextView tvBcoin;
    private TextView tvVipStatus;
    private ImageView ivVipCrown;
    private TextView tvDailyCount;
    private View layoutTaskLogin;
    private View layoutTaskWatch;
    private View layoutTaskCoin;
    private View layoutTaskShare;
    private boolean hasUserInfo;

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
        tvResultsBadge = view.findViewById(R.id.tv_results_badge);
        tvResultsMeta = view.findViewById(R.id.tv_results_meta);

        btnDailyTask.setOnClickListener(v -> runSingleTask("daily"));
        btnLiveTask.setOnClickListener(v -> runSingleTask("live"));
        btnMangaTask.setOnClickListener(v -> runSingleTask("manga"));
        btnVipTask.setOnClickListener(v -> runSingleTask("vip"));
        btnBigPointTask.setOnClickListener(v -> runSingleTask("bigpoint"));
        btnAllTasks.setOnClickListener(v -> runAllTasks());

        initLogViewsIfEnabled(view, R.id.card_logs, R.id.layout_log_header);

        tvAvatar = view.findViewById(R.id.tv_avatar);
        tvUserName = view.findViewById(R.id.tv_user_name);
        tvUserLevel = view.findViewById(R.id.tv_user_level);
        btnRefreshInfo = view.findViewById(R.id.btn_refresh_info);
        pbExp = view.findViewById(R.id.pb_exp);
        tvExp = view.findViewById(R.id.tv_exp);
        tvCoins = view.findViewById(R.id.tv_coins);
        tvBcoin = view.findViewById(R.id.tv_bcoin);
        tvVipStatus = view.findViewById(R.id.tv_vip_status);
        ivVipCrown = view.findViewById(R.id.iv_vip_crown);
        tvDailyCount = view.findViewById(R.id.tv_daily_count);
        layoutTaskLogin = view.findViewById(R.id.layout_task_login);
        layoutTaskWatch = view.findViewById(R.id.layout_task_watch);
        layoutTaskCoin = view.findViewById(R.id.layout_task_coin);
        layoutTaskShare = view.findViewById(R.id.layout_task_share);

        btnRefreshInfo.setOnClickListener(v -> loadUserInfo());
        showEmptyResults();
        loadUserInfo();
    }

    private void loadUserInfo() {
        AppSettings settings = new AppSettings(requireContext());
        String cookie = settings.getBilibiliCookie();
        if (cookie == null || cookie.isEmpty()) {
            hasUserInfo = false;
            renderUnavailable(getString(R.string.bili_account_missing), getString(R.string.bili_exp_hint));
            btnRefreshInfo.setEnabled(true);
            return;
        }

        btnRefreshInfo.setEnabled(false);

        new Thread(() -> {
            try {
                BilibiliApiClient client = new BilibiliApiClient();
                UserInfo userInfo = client.getUserInfo(cookie);
                DailyRewardInfo rewardInfo = client.getDailyRewardInfo(cookie);
                if (!isAdded()) {
                    return;
                }
                requireActivity().runOnUiThread(() -> {
                    if (userInfo == null) {
                        handleUserInfoFailure();
                    } else {
                        hasUserInfo = true;
                        updateUserInfoPanel(userInfo, rewardInfo);
                    }
                    btnRefreshInfo.setEnabled(true);
                });
            } catch (Exception e) {
                AppLogger.log("获取B站用户信息失败: " + e.getMessage());
                if (!isAdded()) {
                    return;
                }
                requireActivity().runOnUiThread(() -> {
                    handleUserInfoFailure();
                    btnRefreshInfo.setEnabled(true);
                });
            }
        }).start();
    }

    private void handleUserInfoFailure() {
        if (!hasUserInfo) {
            renderUnavailable(getString(R.string.bili_account_unavailable), getString(R.string.bili_exp_retry_hint));
        }
    }

    private void renderUnavailable(String name, String expHint) {
        tvAvatar.setText("B");
        tvUserName.setText(name);
        tvUserLevel.setVisibility(View.GONE);
        tvExp.setText(expHint);
        tvExp.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, 0, 0);
        tvCoins.setText("—");
        tvBcoin.setText("—");
        tvVipStatus.setText("—");
        tvVipStatus.setTextColor(ThemeColors.resolve(requireContext(),
                com.puch.autopunchapp.core.R.attr.themeTextSecondary));
        ivVipCrown.setVisibility(View.GONE);
        pbExp.setProgress(0);
        updateTaskStatus(layoutTaskLogin, false);
        updateTaskStatus(layoutTaskWatch, false);
        updateTaskStatus(layoutTaskCoin, false);
        updateTaskStatus(layoutTaskShare, false);
        updateDailyCount(0);
    }

    private void updateUserInfoPanel(UserInfo info, DailyRewardInfo reward) {
        if (info == null) {
            return;
        }
        String name = info.uname == null || info.uname.isEmpty() ? "未知用户" : info.uname;
        tvAvatar.setText(initialOf(name, "B"));
        tvUserName.setText(name);
        tvUserLevel.setText("LV" + info.level);
        tvUserLevel.setVisibility(View.VISIBLE);
        tvCoins.setText(String.valueOf(info.coins));
        tvBcoin.setText(String.valueOf(info.bcoin));
        tvVipStatus.setText(info.getVipText());
        boolean vip = info.isVip();
        tvVipStatus.setTextColor(ThemeColors.resolve(requireContext(), vip
                ? com.puch.autopunchapp.core.R.attr.themeWarningText
                : com.puch.autopunchapp.core.R.attr.themeTextSecondary));
        ivVipCrown.setVisibility(vip ? View.VISIBLE : View.GONE);

        tvExp.setCompoundDrawablesRelativeWithIntrinsicBounds(
                com.puch.autopunchapp.core.R.drawable.ic_mist_star_small, 0, 0, 0);
        if (info.nextExp > 0) {
            pbExp.setProgress(info.getExpProgress());
            tvExp.setText("经验 " + info.currentExp + " / " + info.nextExp);
        } else if (info.level >= 6) {
            pbExp.setProgress(100);
            tvExp.setText("经验 " + info.currentExp + " · 已满级");
        } else {
            pbExp.setProgress(0);
            tvExp.setText(R.string.bili_exp_unknown);
        }

        boolean login = reward != null && reward.login;
        boolean watch = reward != null && reward.watch;
        boolean coins = reward != null && reward.coins;
        boolean share = reward != null && reward.share;
        updateTaskStatus(layoutTaskLogin, login);
        updateTaskStatus(layoutTaskWatch, watch);
        updateTaskStatus(layoutTaskCoin, coins);
        updateTaskStatus(layoutTaskShare, share);
        updateDailyCount((login ? 1 : 0) + (watch ? 1 : 0) + (coins ? 1 : 0) + (share ? 1 : 0));
    }

    private void updateTaskStatus(View taskView, boolean completed) {
        taskView.setSelected(completed);
    }

    private void updateDailyCount(int completed) {
        SpannableStringBuilder count = new SpannableStringBuilder();
        String number = String.valueOf(completed);
        count.append(number);
        count.setSpan(new ForegroundColorSpan(ThemeColors.resolve(requireContext(),
                com.puch.autopunchapp.core.R.attr.themeAccentText)), 0, number.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        count.setSpan(new StyleSpan(Typeface.BOLD), 0, number.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        count.append(getString(R.string.bili_daily_count, 4));
        tvDailyCount.setText(count);
    }

    private String initialOf(String name, String fallback) {
        if (name == null || name.trim().isEmpty()) {
            return fallback;
        }
        String trimmed = name.trim();
        return new String(Character.toChars(trimmed.codePointAt(0))).toUpperCase();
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

    private void prepareForRun() {
        llResults.removeAllViews();
        tvResultsBadge.setVisibility(View.GONE);
        tvResultsMeta.setText(R.string.bili_result_running);
        tvResultsMeta.setVisibility(View.VISIBLE);
    }

    private void runSingleTask(String taskType) {
        if (!checkCookie()) return;

        AppSettings settings = new AppSettings(requireContext());
        String cookie = settings.getBilibiliCookie();
        String chargeUpId = settings.getBilibiliChargeUpId();
        boolean enableCharge = settings.isEnableBilibiliCharge();

        setButtonsEnabled(false);
        prepareForRun();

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
                    default:
                        break;
                }
            } catch (Exception e) {
                AppLogger.log("任务执行异常: " + e.getMessage());
                records.add(new TaskRecord("任务", false, "异常: " + e.getMessage()));
            }

            if (!isAdded()) {
                return;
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

        setButtonsEnabled(false);
        prepareForRun();

        new Thread(() -> {
            // 保留手动执行语义：不启用仅自动模式才执行的权益/充电逻辑。
            BilibiliSignTask signTask = new BilibiliSignTask(settings, false);
            signTask.execute();
            TaskResult<List<TaskRecord>> taskResult = signTask.getResult();
            List<TaskRecord> records = taskResult != null && taskResult.getData() != null
                    ? taskResult.getData() : new ArrayList<>();
            if (!isAdded()) {
                return;
            }
            requireActivity().runOnUiThread(() -> {
                displayResults(records);
                setButtonsEnabled(true);
                loadUserInfo();
            });
        }).start();
    }

    private void showEmptyResults() {
        llResults.removeAllViews();
        View empty = LayoutInflater.from(requireContext()).inflate(
                com.puch.autopunchapp.core.R.layout.item_mist_empty_state, llResults, false);
        ((TextView) empty.findViewById(com.puch.autopunchapp.core.R.id.tv_empty_title))
                .setText(R.string.bili_result_empty_title);
        ((TextView) empty.findViewById(com.puch.autopunchapp.core.R.id.tv_empty_sub))
                .setText(R.string.bili_result_empty_hint);
        llResults.addView(empty);
    }

    private void displayResults(List<TaskRecord> records) {
        llResults.removeAllViews();
        if (records == null || records.isEmpty()) {
            tvResultsMeta.setText(R.string.bili_result_none);
            tvResultsMeta.setVisibility(View.VISIBLE);
            tvResultsBadge.setVisibility(View.GONE);
            showEmptyResults();
            return;
        }

        int successCount = 0;
        for (TaskRecord record : records) {
            if (record.success) {
                successCount++;
            }
        }
        updateResultsBadge(successCount, records.size());
        for (int i = 0; i < records.size(); i++) {
            addResultRow(records.get(i), i == records.size() - 1);
        }
    }

    private void updateResultsBadge(int successCount, int total) {
        tvResultsMeta.setVisibility(View.GONE);
        tvResultsBadge.setVisibility(View.VISIBLE);
        if (successCount == total) {
            tvResultsBadge.setText(R.string.bili_result_all_success);
            tvResultsBadge.setBackgroundResource(com.puch.autopunchapp.core.R.drawable.bg_mist_badge_success);
            tvResultsBadge.setTextColor(ThemeColors.resolve(requireContext(),
                    com.puch.autopunchapp.core.R.attr.themeAccentText));
            tvResultsBadge.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    com.puch.autopunchapp.core.R.drawable.ic_mist_check_small, 0, 0, 0);
        } else {
            tvResultsBadge.setText(successCount == 0
                    ? getString(R.string.bili_result_failed)
                    : getString(R.string.bili_result_partial, successCount, total));
            tvResultsBadge.setBackgroundResource(com.puch.autopunchapp.core.R.drawable.bg_mist_badge_danger);
            tvResultsBadge.setTextColor(ThemeColors.resolve(requireContext(),
                    com.puch.autopunchapp.core.R.attr.themeErrorDeep));
            tvResultsBadge.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    com.puch.autopunchapp.core.R.drawable.ic_mist_warning_small, 0, 0, 0);
        }
    }

    private void addResultRow(TaskRecord record, boolean isLast) {
        View row = LayoutInflater.from(requireContext()).inflate(
                com.puch.autopunchapp.core.R.layout.item_mist_task_result, llResults, false);
        TextView title = row.findViewById(com.puch.autopunchapp.core.R.id.tv_task_result_title);
        TextView message = row.findViewById(com.puch.autopunchapp.core.R.id.tv_task_result_message);
        TextView status = row.findViewById(com.puch.autopunchapp.core.R.id.tv_task_result_status);
        title.setText(record.taskName == null || record.taskName.isEmpty() ? "任务" : record.taskName);
        message.setText(record.message == null || record.message.isEmpty() ? "—" : record.message);
        status.setText(record.success ? R.string.bili_result_status_success : R.string.bili_result_status_failure);
        status.setBackgroundResource(record.success
                ? com.puch.autopunchapp.core.R.drawable.bg_mist_badge_success
                : com.puch.autopunchapp.core.R.drawable.bg_mist_badge_danger);
        status.setTextColor(ThemeColors.resolve(requireContext(), record.success
                ? com.puch.autopunchapp.core.R.attr.themeAccentText
                : com.puch.autopunchapp.core.R.attr.themeErrorDeep));
        row.findViewById(com.puch.autopunchapp.core.R.id.view_task_result_divider)
                .setVisibility(isLast ? View.GONE : View.VISIBLE);
        llResults.addView(row);
    }
}
