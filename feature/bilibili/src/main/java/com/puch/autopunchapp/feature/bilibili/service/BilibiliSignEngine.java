package com.puch.autopunchapp.feature.bilibili.service;

import com.puch.autopunchapp.core.base.AutoTask;
import com.puch.autopunchapp.core.base.TaskResult;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;
import com.puch.autopunchapp.feature.bilibili.config.BilibiliConstants;
import com.puch.autopunchapp.feature.bilibili.model.TaskRecord;
import com.puch.autopunchapp.feature.bilibili.task.BilibiliDailyTask;
import com.puch.autopunchapp.feature.bilibili.task.BilibiliLiveTask;
import com.puch.autopunchapp.feature.bilibili.task.BilibiliMangaTask;
import com.puch.autopunchapp.feature.bilibili.task.BilibiliVipBigPointTask;
import com.puch.autopunchapp.feature.bilibili.task.BilibiliVipTask;

import java.util.ArrayList;
import java.util.List;

/**
 * B站助手业务引擎
 * 根据设置选择性执行每日经验、直播、漫画、大会员、大积分等子任务
 */
public class BilibiliSignEngine {

    private final String cookie;
    private final String chargeUpId;
    private final boolean enableCharge;
    private final boolean autoRun;
    private final AppSettings settings;

    public BilibiliSignEngine(String cookie, String chargeUpId, boolean enableCharge, boolean autoRun, AppSettings settings) {
        this.cookie = cookie;
        this.chargeUpId = chargeUpId;
        this.enableCharge = enableCharge;
        this.autoRun = autoRun;
        this.settings = settings;
    }

    public List<TaskRecord> executeAll() {
        List<TaskRecord> records = new ArrayList<>();

        AppLogger.log(BilibiliConstants.LOG_SEPARATOR_START);

        // 1. 每日经验任务（登录+观看+分享+投币）
        if (settings == null || settings.isEnableBilibiliDailyTask()) {
            try {
                BilibiliDailyTask dailyTask = new BilibiliDailyTask(cookie);
                dailyTask.execute();
                records.add(toRecord(BilibiliConstants.TASK_NAME_DAILY, dailyTask));
            } catch (Exception e) {
                AppLogger.log("每日经验任务执行异常: " + e.getMessage());
                records.add(new TaskRecord(BilibiliConstants.TASK_NAME_DAILY, false, "异常: " + e.getMessage()));
            }
        } else {
            AppLogger.log("每日经验任务: " + BilibiliConstants.LOG_SKIPPED_DISABLED);
        }

        // 2. 直播任务（签到+银瓜子兑硬币）
        if (settings == null || settings.isEnableBilibiliLiveTask()) {
            try {
                BilibiliLiveTask liveTask = new BilibiliLiveTask(cookie);
                liveTask.execute();
                records.add(toRecord(BilibiliConstants.TASK_NAME_LIVE, liveTask));
            } catch (Exception e) {
                AppLogger.log("直播任务执行异常: " + e.getMessage());
                records.add(new TaskRecord(BilibiliConstants.TASK_NAME_LIVE, false, "异常: " + e.getMessage()));
            }
        } else {
            AppLogger.log("直播任务: " + BilibiliConstants.LOG_SKIPPED_DISABLED);
        }

        // 3. 漫画签到
        if (settings == null || settings.isEnableBilibiliMangaTask()) {
            try {
                BilibiliMangaTask mangaTask = new BilibiliMangaTask(cookie);
                mangaTask.execute();
                records.add(toRecord(BilibiliConstants.TASK_NAME_MANGA, mangaTask));
            } catch (Exception e) {
                AppLogger.log("漫画任务执行异常: " + e.getMessage());
                records.add(new TaskRecord(BilibiliConstants.TASK_NAME_MANGA, false, "异常: " + e.getMessage()));
            }
        } else {
            AppLogger.log("漫画任务: " + BilibiliConstants.LOG_SKIPPED_DISABLED);
        }

        // 4. 大会员权益
        if (settings == null || settings.isEnableBilibiliVipTask()) {
            try {
                BilibiliVipTask vipTask = new BilibiliVipTask(cookie, chargeUpId, enableCharge, autoRun);
                vipTask.execute();
                records.add(toRecord(BilibiliConstants.TASK_NAME_VIP, vipTask));
            } catch (Exception e) {
                AppLogger.log("大会员任务执行异常: " + e.getMessage());
                records.add(new TaskRecord(BilibiliConstants.TASK_NAME_VIP, false, "异常: " + e.getMessage()));
            }
        } else {
            AppLogger.log("大会员任务: " + BilibiliConstants.LOG_SKIPPED_DISABLED);
        }

        // 5. 大会员大积分
        if (settings == null || settings.isEnableBilibiliBigPointTask()) {
            try {
                BilibiliVipBigPointTask bigPointTask = new BilibiliVipBigPointTask(cookie);
                bigPointTask.execute();
                records.add(toRecord(BilibiliConstants.TASK_NAME_BIG_POINT, bigPointTask));
            } catch (Exception e) {
                AppLogger.log("大会员大积分任务执行异常: " + e.getMessage());
                records.add(new TaskRecord(BilibiliConstants.TASK_NAME_BIG_POINT, false, "异常: " + e.getMessage()));
            }
        } else {
            AppLogger.log("大会员大积分任务: " + BilibiliConstants.LOG_SKIPPED_DISABLED);
        }

        AppLogger.log(BilibiliConstants.LOG_SEPARATOR_END);
        return records;
    }

    private TaskRecord toRecord(String taskName, AutoTask<?> task) {
        TaskResult<?> result = task.getResult();
        boolean success = result != null && result.isSuccess();
        String message = result != null && result.getMessage() != null
                ? result.getMessage() : "未返回结果";
        return new TaskRecord(taskName, success, success ? "完成" : message);
    }
}
