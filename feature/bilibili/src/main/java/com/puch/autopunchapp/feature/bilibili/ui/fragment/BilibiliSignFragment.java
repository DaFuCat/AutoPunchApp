package com.puch.autopunchapp.feature.bilibili.ui.fragment;

import com.puch.autopunchapp.feature.bilibili.R;
import com.puch.autopunchapp.core.base.BaseLogFragment;
import com.puch.autopunchapp.core.base.TaskResult;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.bilibili.model.TaskRecord;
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

        initLogViews(view, R.id.sv_logs, R.id.tv_logs);
    }

    private boolean checkCookie() {
        AppSettings settings = new AppSettings(requireContext());
        String cookie = settings.getBilibiliCookie();
        if (cookie == null || cookie.isEmpty()) {
            Toast.makeText(requireContext(), "请先前往 设置-B站助手设置-账号信息 配置Cookie", Toast.LENGTH_LONG).show();
            AppLogger.log("B站助手: Cookie未配置，请在设置页配置");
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
                        AppLogger.log("========== 执行每日经验任务 ==========");
                        BilibiliDailyTask dailyTask = new BilibiliDailyTask(cookie);
                        dailyTask.execute();
                        records.add(new TaskRecord("每日经验", dailyTask.getResult() != null && dailyTask.getResult().isSuccess(), "完成"));
                        break;
                    case "live":
                        AppLogger.log("========== 执行直播任务 ==========");
                        BilibiliLiveTask liveTask = new BilibiliLiveTask(cookie);
                        liveTask.execute();
                        records.add(new TaskRecord("直播签到", liveTask.getResult() != null && liveTask.getResult().isSuccess(), "完成"));
                        break;
                    case "manga":
                        AppLogger.log("========== 执行漫画任务 ==========");
                        BilibiliMangaTask mangaTask = new BilibiliMangaTask(cookie);
                        mangaTask.execute();
                        records.add(new TaskRecord("漫画签到", mangaTask.getResult() != null && mangaTask.getResult().isSuccess(), "完成"));
                        break;
                    case "vip":
                        AppLogger.log("========== 执行大会员任务 ==========");
                        BilibiliVipTask vipTask = new BilibiliVipTask(cookie, chargeUpId, enableCharge, false);
                        vipTask.execute();
                        records.add(new TaskRecord("大会员权益", vipTask.getResult() != null && vipTask.getResult().isSuccess(), "完成"));
                        break;
                    case "bigpoint":
                        AppLogger.log("========== 执行大会员大积分任务 ==========");
                        BilibiliVipBigPointTask bigPointTask = new BilibiliVipBigPointTask(cookie);
                        bigPointTask.execute();
                        records.add(new TaskRecord("大会员大积分", bigPointTask.getResult() != null && bigPointTask.getResult().isSuccess(), "完成"));
                        break;
                }
            } catch (Exception e) {
                AppLogger.log("任务执行异常: " + e.getMessage());
                records.add(new TaskRecord("任务", false, "异常: " + e.getMessage()));
            }

            requireActivity().runOnUiThread(() -> {
                displayResults(records);
                setButtonsEnabled(true);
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
            });
        }).start();
    }

    private void displayResults(List<TaskRecord> records) {
        llResults.removeAllViews();
        if (records.isEmpty()) {
            TextView tv = new TextView(requireContext());
            tv.setText("暂无任务记录");
            tv.setTextSize(14);
            tv.setPadding(0, 8, 0, 8);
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
        row.setPadding(0, 10, 0, 10);
        row.setBackgroundColor(Color.parseColor("#E8F0FE"));

        TextView tvName = new TextView(requireContext());
        tvName.setText("任务名称");
        tvName.setTextSize(13);
        tvName.setTypeface(null, android.graphics.Typeface.BOLD);
        tvName.setTextColor(Color.parseColor("#2E5AAC"));
        tvName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2));
        tvName.setPadding(8, 0, 0, 0);

        TextView tvStatus = new TextView(requireContext());
        tvStatus.setText("状态");
        tvStatus.setTextSize(13);
        tvStatus.setTypeface(null, android.graphics.Typeface.BOLD);
        tvStatus.setTextColor(Color.parseColor("#2E5AAC"));
        tvStatus.setGravity(Gravity.CENTER);
        tvStatus.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        TextView tvMsg = new TextView(requireContext());
        tvMsg.setText("结果");
        tvMsg.setTextSize(13);
        tvMsg.setTypeface(null, android.graphics.Typeface.BOLD);
        tvMsg.setTextColor(Color.parseColor("#2E5AAC"));
        tvMsg.setGravity(Gravity.CENTER);
        tvMsg.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        row.addView(tvName);
        row.addView(tvStatus);
        row.addView(tvMsg);
        llResults.addView(row);

        addDivider();
    }

    private void addResultRow(TaskRecord record) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, 10, 0, 10);

        TextView tvName = new TextView(requireContext());
        tvName.setText(record.taskName);
        tvName.setTextSize(13);
        tvName.setTextColor(Color.parseColor("#333333"));
        tvName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2));
        tvName.setPadding(8, 0, 0, 0);

        TextView tvStatus = new TextView(requireContext());
        tvStatus.setText(record.success ? "成功" : "失败");
        tvStatus.setTextSize(13);
        tvStatus.setTextColor(record.success ? Color.parseColor("#4CAF50") : Color.parseColor("#E53935"));
        tvStatus.setGravity(Gravity.CENTER);
        tvStatus.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        TextView tvMsg = new TextView(requireContext());
        tvMsg.setText(record.message);
        tvMsg.setTextSize(13);
        tvMsg.setTextColor(Color.parseColor("#666666"));
        tvMsg.setGravity(Gravity.CENTER);
        tvMsg.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        row.addView(tvName);
        row.addView(tvStatus);
        row.addView(tvMsg);
        llResults.addView(row);

        addDivider();
    }

    private void addDivider() {
        View divider = new View(requireContext());
        divider.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
        divider.setBackgroundColor(Color.parseColor("#EEEEEE"));
        llResults.addView(divider);
    }
}
