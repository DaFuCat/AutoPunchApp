package com.puch.autopunchapp.feature.tieba.ui.fragment;

import com.puch.autopunchapp.feature.tieba.R;
import com.puch.autopunchapp.core.base.BaseLogFragment;
import com.puch.autopunchapp.core.base.TaskResult;
import com.puch.autopunchapp.feature.tieba.task.TiebaSignTask;
import com.puch.autopunchapp.feature.tieba.service.TiebaSignEngine;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

public class TiebaSignFragment extends BaseLogFragment {
    private TextView btnSignAll;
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

        btnSignAll.setOnClickListener(v -> performSignAll());

        initLogViewsIfEnabled(view, R.id.sv_logs, R.id.tv_logs, R.id.card_logs);
        startTimeUpdater(btnSignAll, getString(R.string.one_click_sign));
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
            requireActivity().runOnUiThread(() -> {
                if (records != null) {
                    displayResults(records);
                }
                btnSignAll.setEnabled(true);
                startTimeUpdater(btnSignAll, getString(R.string.one_click_sign));
            });
        }).start();
    }

    private void displayResults(List<TiebaSignEngine.SignRecord> records) {
        llSignResults.removeAllViews();
        if (records.isEmpty()) {
            TextView tv = new TextView(requireContext());
            tv.setText(R.string.no_sign_records);
            tv.setTextSize(14);
            tv.setPadding(0, 8, 0, 8);
            llSignResults.addView(tv);
            return;
        }

        addResultHeader();
        for (TiebaSignEngine.SignRecord record : records) {
            addResultRow(record);
        }
    }

    private void addResultHeader() {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, 10, 0, 10);
        row.setBackgroundColor(Color.parseColor("#E8F0FE"));

        TextView tvName = new TextView(requireContext());
        tvName.setText(R.string.forum_name_header);
        tvName.setTextSize(13);
        tvName.setTypeface(null, android.graphics.Typeface.BOLD);
        tvName.setTextColor(Color.parseColor("#2E5AAC"));
        tvName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2));
        tvName.setPadding(8, 0, 0, 0);

        TextView tvStatus = new TextView(requireContext());
        tvStatus.setText(R.string.status_header);
        tvStatus.setTextSize(13);
        tvStatus.setTypeface(null, android.graphics.Typeface.BOLD);
        tvStatus.setTextColor(Color.parseColor("#2E5AAC"));
        tvStatus.setGravity(Gravity.CENTER);
        tvStatus.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        TextView tvBonus = new TextView(requireContext());
        tvBonus.setText(R.string.bonus_header);
        tvBonus.setTextSize(13);
        tvBonus.setTypeface(null, android.graphics.Typeface.BOLD);
        tvBonus.setTextColor(Color.parseColor("#2E5AAC"));
        tvBonus.setGravity(Gravity.CENTER);
        tvBonus.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        row.addView(tvName);
        row.addView(tvStatus);
        row.addView(tvBonus);
        llSignResults.addView(row);

        addDivider();
    }

    private void addResultRow(TiebaSignEngine.SignRecord record) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, 10, 0, 10);

        TextView tvName = new TextView(requireContext());
        tvName.setText(record.forumName);
        tvName.setTextSize(13);
        tvName.setTextColor(Color.parseColor("#333333"));
        tvName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2));
        tvName.setPadding(8, 0, 0, 0);

        TextView tvStatus = new TextView(requireContext());
        tvStatus.setText(record.message);
        tvStatus.setTextSize(13);
        tvStatus.setTextColor(record.success ? Color.parseColor("#4A90E2") : Color.parseColor("#E53935"));
        tvStatus.setGravity(Gravity.CENTER);
        tvStatus.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        TextView tvBonus = new TextView(requireContext());
        tvBonus.setText(record.bonusPoints > 0 ? "+" + record.bonusPoints : "-");
        tvBonus.setTextSize(13);
        tvBonus.setTextColor(Color.parseColor("#4A90E2"));
        tvBonus.setGravity(Gravity.CENTER);
        tvBonus.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        row.addView(tvName);
        row.addView(tvStatus);
        row.addView(tvBonus);
        llSignResults.addView(row);

        addDivider();
    }

    private void addDivider() {
        View divider = new View(requireContext());
        divider.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
        divider.setBackgroundColor(Color.parseColor("#EEEEEE"));
        llSignResults.addView(divider);
    }
}
