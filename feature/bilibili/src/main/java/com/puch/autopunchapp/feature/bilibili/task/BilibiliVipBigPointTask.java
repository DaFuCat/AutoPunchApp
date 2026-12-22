package com.puch.autopunchapp.feature.bilibili.task;

import com.puch.autopunchapp.core.base.AutoTask;
import com.puch.autopunchapp.core.base.TaskResult;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.feature.bilibili.api.BilibiliApiClient;
import com.puch.autopunchapp.feature.bilibili.config.BilibiliConstants;

/**
 * B站大会员大积分任务
 * 签到、浏览、观看等任务获取大积分
 */
public class BilibiliVipBigPointTask extends AutoTask<Boolean> {

    private final String cookie;
    private final BilibiliApiClient apiClient;

    // 日常任务列表（排除购买类任务，vipmallview需要show.bilibili.com接口暂跳过）
    private static final String[] DAILY_TASK_CODES = {
            "dress-view",      // 浏览装扮商城
            "animatetab",      // 浏览追番频道
            "filmtab",         // 浏览影视频道
            "ogvwatchnew"      // 观看剧集
    };

    public BilibiliVipBigPointTask(String cookie) {
        this.cookie = cookie;
        this.apiClient = new BilibiliApiClient();
    }

    @Override
    protected boolean prepare() {
        if (cookie == null || cookie.isEmpty()) {
            AppLogger.log("大会员大积分任务: " + BilibiliConstants.LOG_COOKIE_MISSING);
            return false;
        }
        return true;
    }

    @Override
    protected TaskResult<Boolean> doExecute() {
        try {
            AppLogger.log(BilibiliConstants.LOG_SEPARATOR_BIG_POINT);

            // 1. 检查大会员状态
            int vipType = apiClient.getVipType(cookie);
            if (vipType == BilibiliConstants.VIP_TYPE_NONE) {
                AppLogger.log("大会员检测: 非大会员，跳过");
                return TaskResult.success("非大会员，跳过", true);
            }
            AppLogger.log("大会员类型: " + (vipType == BilibiliConstants.VIP_TYPE_YEARLY ? "年度大会员" : "大会员"));

            // 2. 兑换大会员经验（专属等级加速包）
            AppLogger.log("大积分任务: 尝试兑换大会员经验");
            boolean expOk = apiClient.obtainVipExperience(cookie);
            if (expOk) {
                AppLogger.log("兑换大会员经验: 成功或已兑换");
            } else {
                AppLogger.log("兑换大会员经验: 失败（可能需先完成每日视频观看）");
            }

            // 3. 签到（先查询状态，未签到再执行）
            AppLogger.log("大积分任务: 尝试签到");
            boolean alreadySigned = apiClient.getVipBigPointThreeDaySign(cookie);
            if (alreadySigned) {
                AppLogger.log("大积分签到: " + BilibiliConstants.LOG_ALREADY_SIGNED);
            } else {
                boolean signOk = apiClient.vipBigPointSign(cookie);
                if (signOk) {
                    AppLogger.log("大积分签到: 成功");
                    alreadySigned = true;
                } else {
                    AppLogger.log("大积分签到: 失败");
                }
            }

            // 4. 获取任务状态
            BilibiliApiClient.VipBigPointCombine combine = apiClient.getVipBigPointCombine(cookie);
            AppLogger.log("当前大积分: " + combine.currentPoints);
            AppLogger.log("今日签到状态: " + (alreadySigned ? "已签到" : "未签到"));

            // 5. 福利任务（bonus）
            doSingleTask(combine, "bonus", "福利任务");

            // 6. 体验任务（privilege）
            doSingleTask(combine, "privilege", "体验任务");

            // 7. 日常任务
            for (String taskCode : DAILY_TASK_CODES) {
                doDailyTask(combine, taskCode);
            }

            // 8. 再次查询，输出最终状态
            BilibiliApiClient.VipBigPointCombine finalCombine = apiClient.getVipBigPointCombine(cookie);
            AppLogger.log("大积分任务完成，当前积分: " + finalCombine.currentPoints);

            return TaskResult.success("大会员大积分任务完成", true);
        } catch (Exception e) {
            AppLogger.log("大会员大积分任务异常: " + e.getMessage());
            return TaskResult.failure("大会员大积分任务异常: " + e.getMessage());
        }
    }

    /**
     * 执行单个福利/体验任务
     */
    private void doSingleTask(BilibiliApiClient.VipBigPointCombine combine, String taskCode, String taskName) {
        try {
            BilibiliApiClient.VipBigPointTask task = combine.findTask(taskCode);
            if (task == null) {
                AppLogger.log(taskName + "[" + taskCode + "]: 任务不存在，跳过");
                return;
            }
            if (task.state == BilibiliConstants.BIGPOINT_TASK_STATE_COMPLETED) {
                AppLogger.log(taskName + "[" + taskCode + "]: 已完成");
                return;
            }

            // 完成任务（bonus/privilege 使用普通 complete）
            AppLogger.log(taskName + "[" + taskCode + "]: 完成任务");
            boolean completeOk = apiClient.completeVipBigPointTask(cookie, taskCode);
            if (completeOk) {
                AppLogger.log(taskName + "[" + taskCode + "]: 完成成功");
            } else {
                AppLogger.log(taskName + "[" + taskCode + "]: 完成失败");
            }
        } catch (Exception e) {
            AppLogger.log(taskName + "[" + taskCode + "]异常: " + e.getMessage());
        }
    }

    /**
     * 执行日常浏览/观看任务
     */
    private void doDailyTask(BilibiliApiClient.VipBigPointCombine combine, String taskCode) {
        try {
            BilibiliApiClient.VipBigPointTask task = combine.findTask(taskCode);
            if (task == null) {
                AppLogger.log("日常任务[" + taskCode + "]: 任务不存在，跳过");
                return;
            }
            if (task.state == BilibiliConstants.BIGPOINT_TASK_STATE_COMPLETED || task.completeTimes >= task.maxTimes) {
                AppLogger.log("日常任务[" + taskCode + "]: 已完成");
                return;
            }

            // 不同任务使用不同的完成接口
            boolean completeOk = false;
            switch (taskCode) {
                case "dress-view":
                case "ogvwatchnew":
                    AppLogger.log("日常任务[" + taskCode + "]: 完成V2任务");
                    completeOk = apiClient.completeVipBigPointTaskV2(cookie, taskCode);
                    break;
                case "animatetab":
                    AppLogger.log("日常任务[" + taskCode + "]: 完成浏览任务 (jp_channel)");
                    completeOk = apiClient.completeVipBigPointView(cookie, "jp_channel");
                    break;
                case "filmtab":
                    AppLogger.log("日常任务[" + taskCode + "]: 完成浏览任务 (tv_channel)");
                    completeOk = apiClient.completeVipBigPointView(cookie, "tv_channel");
                    break;
                default:
                    AppLogger.log("日常任务[" + taskCode + "]: 完成普通任务");
                    completeOk = apiClient.completeVipBigPointTask(cookie, taskCode);
                    break;
            }

            if (completeOk) {
                AppLogger.log("日常任务[" + taskCode + "]: 完成成功");
            } else {
                AppLogger.log("日常任务[" + taskCode + "]: 完成失败");
            }
        } catch (Exception e) {
            AppLogger.log("日常任务[" + taskCode + "]异常: " + e.getMessage());
        }
    }

    @Override
    protected void handleResult(TaskResult<Boolean> result) {
        AppLogger.log(result.getMessage());
    }

    @Override
    protected String getTaskName() {
        return BilibiliConstants.TASK_NAME_BIG_POINT;
    }
}
