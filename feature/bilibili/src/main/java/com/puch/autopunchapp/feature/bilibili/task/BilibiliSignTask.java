package com.puch.autopunchapp.feature.bilibili.task;

import com.puch.autopunchapp.core.base.AutoTask;
import com.puch.autopunchapp.core.base.TaskResult;
import com.puch.autopunchapp.core.health.AutomationHealthStore;
import com.puch.autopunchapp.core.health.TaskHealthPolicy;
import com.puch.autopunchapp.core.health.TaskRunReport;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.bilibili.config.BilibiliConstants;
import com.puch.autopunchapp.feature.bilibili.model.TaskRecord;
import com.puch.autopunchapp.feature.bilibili.service.BilibiliSignEngine;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/**
 * B站助手一键任务（模板方法模式）
 * 继承 AutoTask，复用统一的任务执行流程
 */
public class BilibiliSignTask extends AutoTask<List<TaskRecord>> {

    private final AppSettings settings;
    private final boolean autoRun;

    public BilibiliSignTask(AppSettings settings) {
        this(settings, true);
    }

    public BilibiliSignTask(AppSettings settings, boolean autoRun) {
        this.settings = settings;
        this.autoRun = autoRun;
    }

    @Override
    protected boolean prepare() {
        String cookie = settings.getBilibiliCookie();
        if (cookie == null || cookie.isEmpty()) {
            AppLogger.log("B站助手: " + BilibiliConstants.LOG_COOKIE_MISSING);
            return false;
        }
        return true;
    }

    @Override
    protected TaskResult<List<TaskRecord>> doExecute() {
        try {
            String cookie = settings.getBilibiliCookie();
            String chargeUpId = settings.getBilibiliChargeUpId();
            boolean enableCharge = settings.isEnableBilibiliCharge();

            BilibiliSignEngine engine = new BilibiliSignEngine(
                    cookie, chargeUpId, enableCharge, autoRun, settings);
            List<TaskRecord> records = engine.executeAll();

            return TaskResult.success(BilibiliConstants.TASK_NAME_ALL + "完成", records);
        } catch (Exception e) {
            AppLogger.log(BilibiliConstants.TASK_NAME_ALL + "异常: " + e.getMessage());
            return TaskResult.failure(BilibiliConstants.TASK_NAME_ALL + "异常: " + e.getMessage());
        }
    }

    @Override
    protected void handleResult(TaskResult<List<TaskRecord>> result) {
        if (!result.isSuccess() || result.getData() == null) {
            AppLogger.log(result.getMessage());
            return;
        }
        List<TaskRecord> records = result.getData();
        int successCount = 0;
        for (TaskRecord r : records) {
            if (r.success) successCount++;
        }
        AppLogger.log(BilibiliConstants.TASK_NAME_ALL + "完成: 成功 " + successCount + "/" + records.size() + " 项任务");
    }

    @Override
    protected Context getHealthContext() {
        return settings.getContext();
    }

    @Override
    protected String getHealthTaskId() {
        return AutomationHealthStore.TASK_BILIBILI;
    }

    @Override
    protected String getHealthPreparationFailureReason() {
        return "B站 Cookie 未配置";
    }

    @Override
    protected TaskRunReport describeHealthResult(TaskResult<List<TaskRecord>> result) {
        if (!result.isSuccess() || result.getData() == null) {
            return super.describeHealthResult(result);
        }
        List<TaskRecord> records = result.getData();
        int successCount = 0;
        List<String> reasons = new ArrayList<>();
        for (TaskRecord record : records) {
            if (record.success) {
                successCount++;
            } else {
                String reason = record.message == null || record.message.trim().isEmpty()
                        ? "未返回原因" : record.message;
                reasons.add(record.taskName + "：" + reason);
            }
        }
        return TaskHealthPolicy.aggregate("B站任务", records.size(), successCount,
                TaskHealthPolicy.joinReasons(reasons));
    }

    @Override
    protected String getTaskName() {
        return BilibiliConstants.TASK_NAME_ALL;
    }
}
