package com.puch.autopunchapp.feature.bilibili.task;

import com.puch.autopunchapp.core.base.AutoTask;
import com.puch.autopunchapp.core.base.TaskResult;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.bilibili.config.BilibiliConstants;
import com.puch.autopunchapp.feature.bilibili.model.TaskRecord;
import com.puch.autopunchapp.feature.bilibili.service.BilibiliSignEngine;

import java.util.List;

/**
 * B站助手一键任务（模板方法模式）
 * 继承 AutoTask，复用统一的任务执行流程
 */
public class BilibiliSignTask extends AutoTask<List<TaskRecord>> {

    private final AppSettings settings;

    public BilibiliSignTask(AppSettings settings) {
        this.settings = settings;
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

            BilibiliSignEngine engine = new BilibiliSignEngine(cookie, chargeUpId, enableCharge, true, settings);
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
    protected String getTaskName() {
        return BilibiliConstants.TASK_NAME_ALL;
    }
}
