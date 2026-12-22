package com.puch.autopunchapp.feature.bilibili.task;

import com.puch.autopunchapp.core.base.AutoTask;
import com.puch.autopunchapp.core.base.TaskResult;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.feature.bilibili.api.BilibiliApiClient;
import com.puch.autopunchapp.feature.bilibili.config.BilibiliConstants;

/**
 * B站漫画任务
 * 漫画每日签到
 */
public class BilibiliMangaTask extends AutoTask<Boolean> {

    private final String cookie;
    private final BilibiliApiClient apiClient;

    public BilibiliMangaTask(String cookie) {
        this.cookie = cookie;
        this.apiClient = new BilibiliApiClient();
    }

    @Override
    protected boolean prepare() {
        if (cookie == null || cookie.isEmpty()) {
            AppLogger.log("B站漫画任务: " + BilibiliConstants.LOG_COOKIE_MISSING);
            return false;
        }
        return true;
    }

    @Override
    protected TaskResult<Boolean> doExecute() {
        try {
            AppLogger.log(BilibiliConstants.LOG_SEPARATOR_MANGA);

            boolean signOk = apiClient.mangaSign(cookie);
            if (signOk) {
                AppLogger.log("漫画签到: 成功");
            } else {
                AppLogger.log("漫画签到: 失败或已签到");
            }

            return TaskResult.success("B站漫画任务完成", true);
        } catch (Exception e) {
            AppLogger.log("B站漫画任务异常: " + e.getMessage());
            return TaskResult.failure("B站漫画任务异常: " + e.getMessage());
        }
    }

    @Override
    protected void handleResult(TaskResult<Boolean> result) {
        AppLogger.log(result.getMessage());
    }

    @Override
    protected String getTaskName() {
        return BilibiliConstants.TASK_NAME_MANGA;
    }
}
