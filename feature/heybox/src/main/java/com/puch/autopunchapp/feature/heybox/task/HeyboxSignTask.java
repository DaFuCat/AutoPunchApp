package com.puch.autopunchapp.feature.heybox.task;

import com.puch.autopunchapp.core.base.AutoTask;
import com.puch.autopunchapp.core.base.TaskResult;
import com.puch.autopunchapp.core.health.AutomationHealthStore;
import com.puch.autopunchapp.core.health.TaskHealthPolicy;
import com.puch.autopunchapp.core.health.TaskRunReport;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.heybox.api.HeyboxApiClient;
import com.puch.autopunchapp.feature.heybox.config.HeyboxConstants;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/**
 * 小黑盒一键任务（模板方法模式）
 * 继承 AutoTask，复用统一的任务执行流程
 */
public class HeyboxSignTask extends AutoTask<Boolean> {

    private final AppSettings settings;
    private TaskRunReport healthReport;

    public HeyboxSignTask(AppSettings settings) {
        this.settings = settings;
    }

    @Override
    protected boolean prepare() {
        String cookie = settings.getHeyboxCookie();
        if (cookie == null || cookie.isEmpty()) {
            AppLogger.log("小黑盒: " + HeyboxConstants.LOG_COOKIE_MISSING);
            return false;
        }
        return true;
    }

    @Override
    protected TaskResult<Boolean> doExecute() {
        String cookie = settings.getHeyboxCookie();
        HeyboxApiClient client = new HeyboxApiClient(settings);
        int successSteps = 0;
        List<String> failures = new ArrayList<>();

        try {
            // 每日签到
            AppLogger.log(HeyboxConstants.LOG_SEPARATOR_SIGN);
            if (client.isSignedToday(cookie)) {
                AppLogger.log(HeyboxConstants.TASK_NAME_SIGN + ": " + HeyboxConstants.LOG_ALREADY_SIGNED);
                successSteps++;
            } else {
                boolean signSuccess = client.sign(cookie);
                AppLogger.log(HeyboxConstants.TASK_NAME_SIGN + ": " + (signSuccess ? HeyboxConstants.LOG_SUCCESS : HeyboxConstants.LOG_FAILED));
                if (signSuccess) {
                    successSteps++;
                } else {
                    failures.add("每日签到失败");
                }
            }

            // 分享任务
            AppLogger.log(HeyboxConstants.LOG_SEPARATOR_SHARE);

            // 分享帖子
            boolean sharePost = client.shareEvent(cookie, "post");
            AppLogger.log(HeyboxConstants.TASK_NAME_SHARE_POST + ": " + (sharePost ? HeyboxConstants.LOG_SUCCESS : HeyboxConstants.LOG_FAILED));
            if (sharePost) {
                successSteps++;
            } else {
                failures.add("分享帖子失败");
            }

            // 分享游戏
            boolean shareGame = client.shareEvent(cookie, "game");
            AppLogger.log(HeyboxConstants.TASK_NAME_SHARE_GAME + ": " + (shareGame ? HeyboxConstants.LOG_SUCCESS : HeyboxConstants.LOG_FAILED));
            if (shareGame) {
                successSteps++;
            } else {
                failures.add("分享游戏失败");
            }

            // 分享评价
            boolean shareReview = client.shareEvent(cookie, "review");
            AppLogger.log(HeyboxConstants.TASK_NAME_SHARE_REVIEW + ": " + (shareReview ? HeyboxConstants.LOG_SUCCESS : HeyboxConstants.LOG_FAILED));
            if (shareReview) {
                successSteps++;
            } else {
                failures.add("分享评价失败");
            }

            healthReport = TaskHealthPolicy.aggregate("小黑盒任务", successSteps + failures.size(),
                    successSteps, TaskHealthPolicy.joinReasons(failures));
            return TaskResult.success(HeyboxConstants.TASK_NAME_ALL + "完成", failures.isEmpty());
        } catch (Exception e) {
            AppLogger.log(HeyboxConstants.TASK_NAME_ALL + "异常: " + e.getMessage());
            return TaskResult.failure(HeyboxConstants.TASK_NAME_ALL + "异常: " + e.getMessage());
        }
    }

    @Override
    protected void handleResult(TaskResult<Boolean> result) {
        if (!result.isSuccess()) {
            AppLogger.log(result.getMessage());
            return;
        }
        AppLogger.log(HeyboxConstants.TASK_NAME_ALL + "执行结果: " + (Boolean.TRUE.equals(result.getData()) ? "全部成功" : "部分失败"));
    }

    @Override
    protected Context getHealthContext() {
        return settings.getContext();
    }

    @Override
    protected String getHealthTaskId() {
        return AutomationHealthStore.TASK_HEYBOX;
    }

    @Override
    protected String getHealthPreparationFailureReason() {
        return "小黑盒 Cookie 未配置";
    }

    @Override
    protected TaskRunReport describeHealthResult(TaskResult<Boolean> result) {
        return healthReport != null ? healthReport : super.describeHealthResult(result);
    }

    @Override
    protected String getTaskName() {
        return HeyboxConstants.TASK_NAME_ALL;
    }
}
