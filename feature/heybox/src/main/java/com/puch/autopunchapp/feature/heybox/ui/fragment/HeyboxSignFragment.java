package com.puch.autopunchapp.feature.heybox.ui.fragment;

import com.puch.autopunchapp.core.base.BaseLogFragment;
import com.puch.autopunchapp.core.base.TaskResult;
import com.puch.autopunchapp.core.theme.ThemeColors;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.heybox.R;
import com.puch.autopunchapp.feature.heybox.api.HeyboxApiClient;
import com.puch.autopunchapp.feature.heybox.config.HeyboxConstants;
import com.puch.autopunchapp.feature.heybox.manager.HeyboxLoginManager;
import com.puch.autopunchapp.feature.heybox.model.HeyboxUserInfo;
import com.puch.autopunchapp.feature.heybox.task.HeyboxSignTask;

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
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HeyboxSignFragment extends BaseLogFragment {

    private Button btnSign;
    private Button btnShareTasks;
    private Button btnAllTasks;
    private Button btnRetryInfo;
    private LinearLayout llResults;
    private TextView tvResultsBadge, tvResultsMeta;

    private View cardUserInfo, cardAccountError;
    private TextView tvAvatar;
    private TextView tvUserName;
    private TextView tvUserLevel;
    private TextView btnRefreshInfo;
    private TextView tvHcoin;
    private TextView tvContinuousDays;
    private TextView tvExpValue;
    private ProgressBar progressExp;
    private TextView tvErrorTitle, tvErrorDesc;
    private boolean hasUserInfo;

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
        btnRetryInfo = view.findViewById(R.id.btn_retry_info);
        llResults = view.findViewById(R.id.ll_results);
        tvResultsBadge = view.findViewById(R.id.tv_results_badge);
        tvResultsMeta = view.findViewById(R.id.tv_results_meta);

        btnSign.setOnClickListener(v -> runSingleTask("sign"));
        btnShareTasks.setOnClickListener(v -> runSingleTask("share"));
        btnAllTasks.setOnClickListener(v -> runAllTasks());

        initLogViewsIfEnabled(view, R.id.card_logs, R.id.layout_log_header);

        cardUserInfo = view.findViewById(R.id.card_user_info);
        cardAccountError = view.findViewById(R.id.card_account_error);
        tvAvatar = view.findViewById(R.id.tv_avatar);
        tvUserName = view.findViewById(R.id.tv_user_name);
        tvUserLevel = view.findViewById(R.id.tv_user_level);
        btnRefreshInfo = view.findViewById(R.id.btn_refresh_info);
        tvHcoin = view.findViewById(R.id.tv_hcoin);
        tvContinuousDays = view.findViewById(R.id.tv_continuous_days);
        tvExpValue = view.findViewById(R.id.tv_exp_value);
        progressExp = view.findViewById(R.id.progress_exp);
        tvErrorTitle = view.findViewById(R.id.tv_error_title);
        tvErrorDesc = view.findViewById(R.id.tv_error_desc);

        btnRefreshInfo.setOnClickListener(v -> loadUserInfo());
        btnRetryInfo.setOnClickListener(v -> loadUserInfo());
        showEmptyResults();
        loadUserInfo();
    }

    private void loadUserInfo() {
        AppSettings settings = new AppSettings(requireContext());
        String cookie = settings.getHeyboxCookie();
        if (cookie == null || cookie.isEmpty()) {
            hasUserInfo = false;
            showAccountError(getString(R.string.heybox_account_missing_title),
                    getString(R.string.heybox_account_missing_desc), false);
            return;
        }

        btnRefreshInfo.setEnabled(false);
        showLoadingIfNeeded();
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
                if (!isAdded()) {
                    return;
                }
                requireActivity().runOnUiThread(() -> {
                    if (userInfo == null) {
                        handleUserInfoFailure();
                    } else {
                        hasUserInfo = true;
                        cardAccountError.setVisibility(View.GONE);
                        cardUserInfo.setVisibility(View.VISIBLE);
                        updateUserInfoPanel(userInfo);
                    }
                    btnRefreshInfo.setEnabled(true);
                });
            } catch (Exception e) {
                AppLogger.log("获取小黑盒用户信息失败: " + e.getMessage());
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

    private void showLoadingIfNeeded() {
        if (hasUserInfo) {
            return;
        }
        cardAccountError.setVisibility(View.GONE);
        cardUserInfo.setVisibility(View.VISIBLE);
        tvAvatar.setText("盒");
        tvUserName.setText(R.string.heybox_account_syncing);
        tvUserLevel.setVisibility(View.GONE);
        tvHcoin.setText("—");
        tvContinuousDays.setText("—");
        tvExpValue.setText("—");
        progressExp.setProgress(0);
    }

    private void handleUserInfoFailure() {
        if (!hasUserInfo) {
            showAccountError(getString(R.string.heybox_account_failed_title),
                    getString(R.string.heybox_account_failed_desc), true);
        }
    }

    private void showAccountError(String title, String desc, boolean canRetry) {
        cardUserInfo.setVisibility(View.GONE);
        cardAccountError.setVisibility(View.VISIBLE);
        tvErrorTitle.setText(title);
        tvErrorDesc.setText(desc);
        btnRetryInfo.setVisibility(canRetry ? View.VISIBLE : View.GONE);
        btnRetryInfo.setEnabled(canRetry);
    }

    private void updateUserInfoPanel(HeyboxUserInfo info) {
        if (info == null) return;
        String name = info.username == null || info.username.isEmpty() ? "未知用户" : info.username;
        tvAvatar.setText(initialOf(name, "盒"));
        tvUserName.setText(name);
        tvUserLevel.setText("LV" + info.level);
        tvUserLevel.setVisibility(View.VISIBLE);
        tvHcoin.setText(String.valueOf(info.hCoin));
        tvContinuousDays.setText(info.continuousDays + "天");
        if (info.maxExp > 0) {
            int progress = Math.min(100, (int) ((long) info.exp * 100 / info.maxExp));
            progressExp.setProgress(progress);
            setExpValue(info.exp, info.maxExp);
        } else {
            progressExp.setProgress(0);
            setExpValue(info.exp, -1);
        }
    }

    private void setExpValue(int exp, int maxExp) {
        SpannableStringBuilder value = new SpannableStringBuilder();
        String current = String.valueOf(exp);
        value.append(current);
        value.setSpan(new StyleSpan(Typeface.BOLD), 0, current.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        value.setSpan(new ForegroundColorSpan(ThemeColors.resolve(requireContext(),
                com.puch.autopunchapp.core.R.attr.themeTextBody)), 0, current.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        value.append(" / ");
        int tailStart = value.length();
        value.append(maxExp > 0 ? String.valueOf(maxExp) : "—");
        value.setSpan(new ForegroundColorSpan(ThemeColors.resolve(requireContext(),
                com.puch.autopunchapp.core.R.attr.themeTextTertiary)), tailStart, value.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        tvExpValue.setText(value);
    }

    private String initialOf(String name, String fallback) {
        if (name == null || name.trim().isEmpty()) {
            return fallback;
        }
        String trimmed = name.trim();
        return new String(Character.toChars(trimmed.codePointAt(0))).toUpperCase(Locale.getDefault());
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
    }

    private void prepareForRun() {
        llResults.removeAllViews();
        tvResultsBadge.setVisibility(View.GONE);
        tvResultsMeta.setText(R.string.heybox_result_running);
        tvResultsMeta.setVisibility(View.VISIBLE);
    }

    private void runSingleTask(String taskType) {
        if (!checkCookie()) return;

        AppSettings settings = new AppSettings(requireContext());
        String cookie = settings.getHeyboxCookie();

        setButtonsEnabled(false);
        prepareForRun();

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

        setButtonsEnabled(false);
        prepareForRun();

        new Thread(() -> {
            AppSettings settings = new AppSettings(requireContext());
            HeyboxSignTask task = new HeyboxSignTask(settings);
            task.execute();
            TaskResult result = task.getResult();

            List<TaskRecord> records = new ArrayList<>();
            records.add(new TaskRecord(HeyboxConstants.TASK_NAME_ALL, result != null && result.isSuccess(), result != null ? result.getMessage() : "未知"));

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
                .setText(R.string.heybox_result_empty_title);
        ((TextView) empty.findViewById(com.puch.autopunchapp.core.R.id.tv_empty_sub))
                .setText(R.string.heybox_result_empty_hint);
        llResults.addView(empty);
    }

    private void displayResults(List<TaskRecord> records) {
        llResults.removeAllViews();
        if (records == null || records.isEmpty()) {
            tvResultsMeta.setText(R.string.heybox_result_none);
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
            tvResultsBadge.setText(R.string.heybox_result_all_success);
            tvResultsBadge.setBackgroundResource(com.puch.autopunchapp.core.R.drawable.bg_mist_badge_success);
            tvResultsBadge.setTextColor(ThemeColors.resolve(requireContext(),
                    com.puch.autopunchapp.core.R.attr.themeAccentText));
            tvResultsBadge.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    com.puch.autopunchapp.core.R.drawable.ic_mist_check_small, 0, 0, 0);
        } else {
            tvResultsBadge.setText(successCount == 0
                    ? getString(R.string.heybox_result_failed)
                    : getString(R.string.heybox_result_partial, successCount, total));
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
        status.setText(record.success ? R.string.heybox_result_status_success : R.string.heybox_result_status_failure);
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
