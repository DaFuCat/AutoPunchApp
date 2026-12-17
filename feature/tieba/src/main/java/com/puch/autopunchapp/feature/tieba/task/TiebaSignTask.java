package com.puch.autopunchapp.feature.tieba.task;

import com.puch.autopunchapp.core.base.AutoTask;
import com.puch.autopunchapp.core.base.TaskResult;
import com.puch.autopunchapp.feature.tieba.service.TiebaSignEngine;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;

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
