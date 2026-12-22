package com.puch.autopunchapp.feature.bilibili.task;

import com.puch.autopunchapp.core.base.AutoTask;
import com.puch.autopunchapp.core.base.TaskResult;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.feature.bilibili.api.BilibiliApiClient;
import com.puch.autopunchapp.feature.bilibili.config.BilibiliConstants;

/**
 * B站直播任务
 * 直播签到 + 银瓜子兑换硬币
 */
public class BilibiliLiveTask extends AutoTask<Boolean> {

    private final String cookie;
    private final BilibiliApiClient apiClient;

    public BilibiliLiveTask(String cookie) {
        this.cookie = cookie;
        this.apiClient = new BilibiliApiClient();
    }

    @Override
    protected boolean prepare() {
        if (cookie == null || cookie.isEmpty()) {
            AppLogger.log("B站直播任务: " + BilibiliConstants.LOG_COOKIE_MISSING);
            return false;
        }
        return true;
    }

    @Override
    protected TaskResult<Boolean> doExecute() {
        try {
            AppLogger.log(BilibiliConstants.LOG_SEPARATOR_LIVE);

            // 1. 直播签到
            boolean signOk = apiClient.liveSign(cookie);
            if (signOk) {
                AppLogger.log("直播签到: 成功");
            } else {
                AppLogger.log("直播签到: 失败或已签到");
            }

            // 2. 银瓜子兑换硬币
            BilibiliApiClient.LiveWalletStatus wallet = apiClient.getLiveWalletStatus(cookie);
            AppLogger.log("直播钱包: 银瓜子=" + wallet.silver + ", 硬币=" + wallet.coin
                    + ", 今日剩余兑换次数=" + wallet.silver2coinLeft);

            if (wallet.silver2coinLeft > 0 && wallet.silver >= BilibiliConstants.LIVE_SILVER2COIN_THRESHOLD) {
                boolean exchangeOk = apiClient.silver2coin(cookie);
                if (exchangeOk) {
                    AppLogger.log("银瓜子兑换: 成功兑换1枚硬币");
                } else {
                    AppLogger.log("银瓜子兑换: 失败");
                }
            } else {
                AppLogger.log("银瓜子兑换: 不满足条件（需银瓜子>=" + BilibiliConstants.LIVE_SILVER2COIN_THRESHOLD + "且今日有剩余次数）");
            }

            return TaskResult.success("B站直播任务完成", true);
        } catch (Exception e) {
            AppLogger.log("B站直播任务异常: " + e.getMessage());
            return TaskResult.failure("B站直播任务异常: " + e.getMessage());
        }
    }

    @Override
    protected void handleResult(TaskResult<Boolean> result) {
        AppLogger.log(result.getMessage());
    }

    @Override
    protected String getTaskName() {
        return BilibiliConstants.TASK_NAME_LIVE;
    }
}
