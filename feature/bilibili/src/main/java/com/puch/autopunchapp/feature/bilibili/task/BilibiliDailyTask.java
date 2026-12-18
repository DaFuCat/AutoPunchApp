package com.puch.autopunchapp.feature.bilibili.task;

import com.puch.autopunchapp.core.base.AutoTask;
import com.puch.autopunchapp.core.base.TaskResult;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.feature.bilibili.api.BilibiliApiClient;
import com.puch.autopunchapp.feature.bilibili.model.DailyRewardInfo;
import com.puch.autopunchapp.feature.bilibili.model.VideoInfo;

import java.util.List;

/**
 * B站每日经验任务
 * 登录(5经验) + 观看视频(5经验) + 分享视频(5经验) + 投币5枚(50经验) = 65经验
 */
public class BilibiliDailyTask extends AutoTask<Boolean> {

    private final String cookie;
    private final BilibiliApiClient apiClient;

    public BilibiliDailyTask(String cookie) {
        this.cookie = cookie;
        this.apiClient = new BilibiliApiClient();
    }

    @Override
    protected boolean prepare() {
        if (cookie == null || cookie.isEmpty()) {
            AppLogger.log("B站每日任务: Cookie未配置");
            return false;
        }
        return true;
    }

    @Override
    protected TaskResult<Boolean> doExecute() {
        try {
            AppLogger.log("========== B站每日经验任务 ==========");

            // 1. 确认登录状态（触发每日登录奖励1硬币+5经验）
            boolean loginOk = apiClient.nav(cookie);
            if (loginOk) {
                AppLogger.log("每日登录: 已确认登录状态（自动领取1硬币）");
            } else {
                AppLogger.log("每日登录: 登录状态异常");
            }

            // 获取每日任务完成情况
            DailyRewardInfo rewardInfo = apiClient.getDailyRewardInfo(cookie);
            AppLogger.log("当前经验进度: 登录=" + rewardInfo.login + ", 观看=" + rewardInfo.watch
                    + ", 投币=" + rewardInfo.coinsCount + "/50, 分享=" + rewardInfo.share);

            // 2. 观看视频（5经验）
            if (!rewardInfo.watch) {
                boolean watchOk = doWatchVideo();
                if (watchOk) {
                    AppLogger.log("观看视频: 完成 (+5经验)");
                } else {
                    AppLogger.log("观看视频: 失败");
                }
            } else {
                AppLogger.log("观看视频: 今日已完成");
            }

            // 3. 分享视频（5经验）
            if (!rewardInfo.share) {
                boolean shareOk = doShareVideo();
                if (shareOk) {
                    AppLogger.log("分享视频: 完成 (+5经验)");
                } else {
                    AppLogger.log("分享视频: 失败");
                }
            } else {
                AppLogger.log("分享视频: 今日已完成");
            }

            // 4. 投币（每枚10经验，上限50经验=5枚）
            int needCoins = Math.max(0, (50 - rewardInfo.coinsCount) / 10);
            if (needCoins > 0) {
                AppLogger.log("投币任务: 还需投 " + needCoins + " 枚硬币");
                int actualCoins = doAddCoins(needCoins);
                AppLogger.log("投币任务: 实际投币 " + actualCoins + " 枚 (+" + (actualCoins * 10) + "经验)");
            } else {
                AppLogger.log("投币任务: 今日已完成");
            }

            // 再次查询进度
            DailyRewardInfo finalInfo = apiClient.getDailyRewardInfo(cookie);
            int totalExp = 0;
            if (finalInfo.login) totalExp += 5;
            if (finalInfo.watch) totalExp += 5;
            if (finalInfo.share) totalExp += 5;
            totalExp += finalInfo.coinsCount;
            AppLogger.log("今日经验总计: " + totalExp + "/65");

            return TaskResult.success("B站每日经验任务完成", true);
        } catch (Exception e) {
            AppLogger.log("B站每日任务异常: " + e.getMessage());
            return TaskResult.failure("B站每日任务异常: " + e.getMessage());
        }
    }

    private boolean doWatchVideo() {
        try {
            List<VideoInfo> videos = apiClient.getRankingVideos(cookie);
            if (videos.isEmpty()) {
                AppLogger.log("获取视频列表失败，无法完成观看任务");
                return false;
            }
            VideoInfo video = videos.get(0);
            // 上报观看心跳，playedTime=30秒模拟观看
            return apiClient.uploadHeartbeat(cookie, video.aid, 30);
        } catch (Exception e) {
            AppLogger.log("观看视频异常: " + e.getMessage());
            return false;
        }
    }

    private boolean doShareVideo() {
        try {
            List<VideoInfo> videos = apiClient.getRankingVideos(cookie);
            if (videos.isEmpty()) {
                AppLogger.log("获取视频列表失败，无法完成分享任务");
                return false;
            }
            VideoInfo video = videos.get(0);
            return apiClient.shareVideo(cookie, video.aid);
        } catch (Exception e) {
            AppLogger.log("分享视频异常: " + e.getMessage());
            return false;
        }
    }

    private int doAddCoins(int targetCoins) {
        int successCount = 0;
        try {
            List<VideoInfo> videos = apiClient.getRankingVideos(cookie);
            if (videos.isEmpty()) {
                AppLogger.log("获取视频列表失败，无法完成投币任务");
                return 0;
            }

            for (VideoInfo video : videos) {
                if (successCount >= targetCoins) break;

                // 检查是否已经投过币
                boolean hasCoined = apiClient.hasCoined(cookie, video.aid);
                if (hasCoined) {
                    AppLogger.log("视频 " + video.bvid + " 已投币，跳过");
                    continue;
                }

                // 投1枚币
                boolean ok = apiClient.addCoin(cookie, video.aid, video.bvid, 1, false);
                if (ok) {
                    successCount++;
                    AppLogger.log("为视频 " + video.bvid + " 投币成功");
                } else {
                    AppLogger.log("为视频 " + video.bvid + " 投币失败");
                }

                // 投币间隔，避免请求过快
                try {
                    Thread.sleep(1500);
                } catch (InterruptedException ignored) {
                }
            }
        } catch (Exception e) {
            AppLogger.log("投币任务异常: " + e.getMessage());
        }
        return successCount;
    }

    @Override
    protected void handleResult(TaskResult<Boolean> result) {
        AppLogger.log(result.getMessage());
    }

    @Override
    protected String getTaskName() {
        return "B站每日经验任务";
    }
}
