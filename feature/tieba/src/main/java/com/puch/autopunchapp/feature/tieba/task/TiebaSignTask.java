package com.puch.autopunchapp.feature.tieba.task;

import com.puch.autopunchapp.core.base.AutoTask;
import com.puch.autopunchapp.core.base.TaskResult;
import com.puch.autopunchapp.core.health.AutomationHealthStore;
import com.puch.autopunchapp.core.health.TaskHealthPolicy;
import com.puch.autopunchapp.core.health.TaskRunReport;
import com.puch.autopunchapp.feature.tieba.service.TiebaSignEngine;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/**
 * 贴吧签到任务（模板方法模式实现）
 * 继承 AutoTask，复用统一的任务执行流程
 */
public class TiebaSignTask extends AutoTask<List<TiebaSignEngine.SignRecord>> {

    private final AppSettings settings;

    public TiebaSignTask(AppSettings settings) {
        this.settings = settings;
    }

    @Override
    protected boolean prepare() {
        String cookie = settings.getTiebaCookie();
        if (cookie.isEmpty()) {
            AppLogger.log("贴吧签到失败: Cookie未配置");
            return false;
        }
        return true;
    }

    @Override
    protected TaskResult<List<TiebaSignEngine.SignRecord>> doExecute() {
        try {
            String cookie = settings.getTiebaCookie();
            String portrait = settings.getTiebaUserId();
            TiebaSignEngine engine = new TiebaSignEngine(cookie, portrait);
            List<TiebaSignEngine.SignRecord> records = engine.signAll();
            return TaskResult.success("贴吧签到完成", records);
        } catch (Exception e) {
            return TaskResult.failure("贴吧签到异常: " + e.getMessage());
        }
    }

    @Override
    protected Context getHealthContext() {
        return settings.getContext();
    }

    @Override
    protected String getHealthTaskId() {
        return AutomationHealthStore.TASK_TIEBA;
    }

    @Override
    protected String getHealthPreparationFailureReason() {
        return "贴吧 Cookie 未配置";
    }

    @Override
    protected TaskRunReport describeHealthResult(TaskResult<List<TiebaSignEngine.SignRecord>> result) {
        if (!result.isSuccess() || result.getData() == null) {
            return super.describeHealthResult(result);
        }
        List<TiebaSignEngine.SignRecord> records = result.getData();
        int successCount = 0;
        List<String> reasons = new ArrayList<>();
        for (TiebaSignEngine.SignRecord record : records) {
            if (record.success) {
                successCount++;
            } else if (record.message != null && !record.message.trim().isEmpty()) {
                reasons.add(record.message);
            }
        }
        return TaskHealthPolicy.aggregate("贴吧签到", records.size(), successCount,
                TaskHealthPolicy.joinReasons(reasons));
    }

    @Override
    protected void handleResult(TaskResult<List<TiebaSignEngine.SignRecord>> result) {
        if (!result.isSuccess() || result.getData() == null) {
            AppLogger.log(result.getMessage());
            return;
        }
        List<TiebaSignEngine.SignRecord> records = result.getData();
        int successCount = 0;
        for (TiebaSignEngine.SignRecord r : records) {
            if (r.success) successCount++;
        }
        AppLogger.log("贴吧签到完成: 成功 " + successCount + "/" + records.size() + " 个");
    }

    @Override
    protected String getTaskName() {
        return "贴吧一键签到";
    }
}
