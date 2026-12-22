package com.puch.autopunchapp.feature.bilibili.task;

import com.puch.autopunchapp.core.base.AutoTask;
import com.puch.autopunchapp.core.base.TaskResult;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.feature.bilibili.api.BilibiliApiClient;
import com.puch.autopunchapp.feature.bilibili.config.BilibiliConstants;

import java.util.Calendar;

/**
 * B站大会员任务
 * 月初领B币券/漫画券，月底过期前自动充电
 */
public class BilibiliVipTask extends AutoTask<Boolean> {

    private final String cookie;
    private final String chargeUpId;
    private final boolean enableCharge;
    private final boolean autoRun;
    private final BilibiliApiClient apiClient;

    public BilibiliVipTask(String cookie, String chargeUpId, boolean enableCharge, boolean autoRun) {
        this.cookie = cookie;
        this.chargeUpId = chargeUpId;
        this.enableCharge = enableCharge;
        this.autoRun = autoRun;
        this.apiClient = new BilibiliApiClient();
    }

    @Override
    protected boolean prepare() {
        if (cookie == null || cookie.isEmpty()) {
            AppLogger.log("B站大会员任务: " + BilibiliConstants.LOG_COOKIE_MISSING);
            return false;
        }
        return true;
    }

    @Override
    protected TaskResult<Boolean> doExecute() {
        try {
            AppLogger.log(BilibiliConstants.LOG_SEPARATOR_VIP);

            // 查询大会员身份
            int vipType = apiClient.getVipType(cookie);
            if (vipType == BilibiliConstants.VIP_TYPE_NONE) {
                AppLogger.log("大会员检测: 非大会员，跳过权益任务");
                return TaskResult.success("非大会员，跳过", true);
            }

            AppLogger.log("大会员类型: " + (vipType == BilibiliConstants.VIP_TYPE_YEARLY ? "年度大会员" : "大会员"));

            int day = Calendar.getInstance().get(Calendar.DAY_OF_MONTH);
            int lastDay = Calendar.getInstance().getActualMaximum(Calendar.DAY_OF_MONTH);

            // 1. 领取月度权益
            // 手动执行：不限日期每次都尝试；自动执行：只在月初截止日前尝试，减少无效请求
            if (!autoRun || day <= BilibiliConstants.VIP_PRIVILEGE_CLAIM_END_DAY) {
                if (autoRun) {
                    AppLogger.log("月初权益领取: 尝试领取B币券和大会员福利");
                } else {
                    AppLogger.log("权益领取: 尝试领取B币券和大会员福利");
                }

                boolean bCoinOk = apiClient.receiveVipPrivilege(cookie, BilibiliConstants.VIP_PRIVILEGE_TYPE_B_COIN);
                if (bCoinOk) {
                    AppLogger.log("领取B币券: 成功或已领取");
                } else {
                    AppLogger.log("领取B币券: 失败");
                }

                boolean benefitOk = apiClient.receiveVipPrivilege(cookie, BilibiliConstants.VIP_PRIVILEGE_TYPE_BENEFIT);
                if (benefitOk) {
                    AppLogger.log("领取大会员福利: 成功或已领取");
                } else {
                    AppLogger.log("领取大会员福利: 失败");
                }
            } else {
                AppLogger.log("月初权益领取: 当前非月初，跳过领取（自动执行模式）");
            }

            // 2. 月底自动充电（月底起始日到最后一天，且B币券已领取时尝试）
            if (enableCharge && day >= BilibiliConstants.VIP_CHARGE_START_DAY) {
                AppLogger.log("月底充电: 检测是否需要充电");

                // 重新查询权益状态
                BilibiliApiClient.VipPrivilegeInfo currentInfo = apiClient.getVipPrivilegeMy(cookie);
                if (currentInfo.bCoinCouponState == 1) {
                    String targetUpId = (chargeUpId != null && !chargeUpId.isEmpty()) ? chargeUpId : extractUserId(cookie);
                    if (targetUpId != null && !targetUpId.isEmpty()) {
                        boolean chargeOk = apiClient.charge(cookie, targetUpId, BilibiliConstants.VIP_CHARGE_ELEC_NUM, BilibiliConstants.VIP_CHARGE_BP_NUM);
                        if (chargeOk) {
                            AppLogger.log("月底充电: 成功使用B币券充电");
                        } else {
                            AppLogger.log("月底充电: 失败");
                        }
                    } else {
                        AppLogger.log("月底充电: 未配置充电对象UP主ID");
                    }
                } else {
                    AppLogger.log("月底充电: B币券未领取或已使用，跳过");
                }
            } else {
                if (!enableCharge) {
                    AppLogger.log("月底充电: 已关闭");
                } else {
                    AppLogger.log("月底充电: 当前非月底，跳过");
                }
            }

            return TaskResult.success("B站大会员任务完成", true);
        } catch (Exception e) {
            AppLogger.log("B站大会员任务异常: " + e.getMessage());
            return TaskResult.failure("B站大会员任务异常: " + e.getMessage());
        }
    }

    private String extractUserId(String cookie) {
        return BilibiliConstants.extractCookieValue(cookie, BilibiliConstants.COOKIE_KEY_USER_ID);
    }

    @Override
    protected void handleResult(TaskResult<Boolean> result) {
        AppLogger.log(result.getMessage());
    }

    @Override
    protected String getTaskName() {
        return BilibiliConstants.TASK_NAME_VIP;
    }
}
