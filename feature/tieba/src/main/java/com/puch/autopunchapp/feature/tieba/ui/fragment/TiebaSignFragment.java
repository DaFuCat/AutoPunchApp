package com.puch.autopunchapp.feature.tieba.ui.fragment;

import com.puch.autopunchapp.core.base.BaseLogFragment;
import com.puch.autopunchapp.core.base.TaskResult;
import com.puch.autopunchapp.core.theme.ThemeColors;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.tieba.R;
import com.puch.autopunchapp.feature.tieba.service.TiebaSignEngine;
import com.puch.autopunchapp.feature.tieba.task.TiebaSignTask;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;
import java.util.Locale;

public class TiebaSignFragment extends BaseLogFragment {
    private TextView btnSignAll, tvResultsBadge, tvResultsMeta;
    private LinearLayout llSignResults;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_tieba_sign, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initViews(view);
    }

    private void initViews(View view) {
        btnSignAll = view.findViewById(R.id.btn_sign_all);
        llSignResults = view.findViewById(R.id.ll_sign_results);
        tvResultsBadge = view.findViewById(R.id.tv_results_badge);
        tvResultsMeta = view.findViewById(R.id.tv_results_meta);

        btnSignAll.setOnClickListener(v -> performSignAll());

        initLogViewsIfEnabled(view, R.id.card_logs, R.id.layout_log_header);
        showEmptyResults();
    }

    private void performSignAll() {
        AppSettings settings = new AppSettings(requireContext());
        String cookie = settings.getTiebaCookie();

        if (cookie.isEmpty()) {
            Toast.makeText(requireContext(), getString(R.string.tieba_cookie_required), Toast.LENGTH_LONG).show();
            AppLogger.log("贴吧签到失败: Cookie未配置");
            return;
        }

        AppLogger.log("开始执行贴吧一键签到...");
        btnSignAll.setEnabled(false);
        btnSignAll.setText(R.string.signing_in);

        new Thread(() -> {
            TiebaSignTask task = new TiebaSignTask(settings);
            task.execute();
            TaskResult<List<TiebaSignEngine.SignRecord>> result = task.getResult();
            List<TiebaSignEngine.SignRecord> records = result != null ? result.getData() : null;
            if (!isAdded()) {
                return;
            }
            requireActivity().runOnUiThread(() -> {
                if (records == null) {
                    tvResultsMeta.setText(R.string.tieba_result_none);
                    tvResultsMeta.setVisibility(View.VISIBLE);
                    tvResultsBadge.setVisibility(View.GONE);
                    showEmptyResults();
                } else {
                    displayResults(records);
                }
                btnSignAll.setEnabled(true);
                btnSignAll.setText(R.string.one_click_sign);
            });
        }).start();
    }

    private void showEmptyResults() {
        llSignResults.removeAllViews();
        View empty = LayoutInflater.from(requireContext()).inflate(
                com.puch.autopunchapp.core.R.layout.item_mist_empty_state, llSignResults, false);
        ((TextView) empty.findViewById(com.puch.autopunchapp.core.R.id.tv_empty_title))
                .setText(R.string.tieba_result_empty_title);
        ((TextView) empty.findViewById(com.puch.autopunchapp.core.R.id.tv_empty_sub))
                .setText(R.string.tieba_result_empty_hint);
        llSignResults.addView(empty);
    }

    private void displayResults(List<TiebaSignEngine.SignRecord> records) {
        llSignResults.removeAllViews();
        if (records.isEmpty()) {
            tvResultsMeta.setText(R.string.tieba_result_none);
            tvResultsMeta.setVisibility(View.VISIBLE);
            tvResultsBadge.setVisibility(View.GONE);
            showEmptyResults();
            return;
        }

        int successCount = 0;
        for (TiebaSignEngine.SignRecord record : records) {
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
            tvResultsBadge.setText(R.string.tieba_result_all_success);
            tvResultsBadge.setBackgroundResource(com.puch.autopunchapp.core.R.drawable.bg_mist_badge_success);
            tvResultsBadge.setTextColor(ThemeColors.resolve(requireContext(),
                    com.puch.autopunchapp.core.R.attr.themeAccentText));
            tvResultsBadge.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    com.puch.autopunchapp.core.R.drawable.ic_mist_check_small, 0, 0, 0);
        } else {
            tvResultsBadge.setText(successCount == 0
                    ? getString(R.string.tieba_result_failed)
                    : getString(R.string.tieba_result_partial, successCount, total));
            tvResultsBadge.setBackgroundResource(com.puch.autopunchapp.core.R.drawable.bg_mist_badge_danger);
            tvResultsBadge.setTextColor(ThemeColors.resolve(requireContext(),
                    com.puch.autopunchapp.core.R.attr.themeErrorDeep));
            tvResultsBadge.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    com.puch.autopunchapp.core.R.drawable.ic_mist_warning_small, 0, 0, 0);
        }
    }

    private void addResultRow(TiebaSignEngine.SignRecord record, boolean isLast) {
        View row = LayoutInflater.from(requireContext()).inflate(R.layout.item_tieba_result, llSignResults, false);
        String forumName = record.forumName == null || record.forumName.trim().isEmpty()
                ? "未知" : record.forumName.trim();
        ((TextView) row.findViewById(R.id.tv_forum_avatar)).setText(initialOf(forumName));
        ((TextView) row.findViewById(R.id.tv_forum_name)).setText(forumName);

        TextView message = row.findViewById(R.id.tv_forum_message);
        message.setText(record.message == null || record.message.isEmpty() ? "—" : record.message);
        message.setTextColor(ThemeColors.resolve(requireContext(), record.success
                ? com.puch.autopunchapp.core.R.attr.themeAccentText
                : com.puch.autopunchapp.core.R.attr.themeErrorDeep));

        TextView points = row.findViewById(R.id.tv_forum_points);
        boolean hasPoints = record.bonusPoints > 0;
        points.setText(hasPoints ? getString(R.string.tieba_points_format, record.bonusPoints) : "—");
        points.setTextColor(ThemeColors.resolve(requireContext(), hasPoints
                ? com.puch.autopunchapp.core.R.attr.themeAccentText
                : com.puch.autopunchapp.core.R.attr.themeTextSecondary));
        row.findViewById(R.id.view_forum_divider).setVisibility(isLast ? View.GONE : View.VISIBLE);
        llSignResults.addView(row);
    }

    private String initialOf(String name) {
        if (name == null || name.isEmpty()) {
            return "?";
        }
        int codePoint = name.codePointAt(0);
        return new String(Character.toChars(codePoint)).toUpperCase(Locale.getDefault());
    }
}
