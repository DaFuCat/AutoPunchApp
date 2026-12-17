package com.puch.autopunchapp.feature.checkin.task;

import com.puch.autopunchapp.feature.checkin.manager.CheckInManager;
import com.puch.autopunchapp.core.base.AutoTask;
import com.puch.autopunchapp.core.base.TaskResult;
import com.puch.autopunchapp.core.util.AppLogger;
import com.puch.autopunchapp.core.util.AppSettings;

import android.content.Context;

/**
 * 打卡任务（模板方法模式实现）
 * 封装上班打卡、下班打卡、补卡、保活等操作
 * 通过 CheckInType 区分不同的打卡行为
 */
public class CheckInTask extends AutoTask<Boolean> {

    public enum CheckInType {
        MORNING, EVENING, MAKEUP, KEEP_ALIVE
    }

    private final Context context;
    private final CheckInType type;
    private final int makeupHour;

    public CheckInTask(Context context, CheckInType type) {
        this(context, type, -1);
    }

    public CheckInTask(Context context, CheckInType type, int makeupHour) {
        this.context = context;
        this.type = type;
        this.makeupHour = makeupHour;
    }

    @Override
    protected boolean prepare() {
        AppSettings settings = new AppSettings(context);
        if (settings.getUsername().isEmpty() || settings.getPassword().isEmpty()) {
            AppLogger.log(getTaskName() + " 准备失败: 用户名或密码未配置");
            return false;
        }
        return true;
    }

    @Override
    protected TaskResult<Boolean> doExecute() {
        CheckInManager manager = new CheckInManager(context);
        switch (type) {
            case MORNING:
                manager.doMorningCheckIn();
                return TaskResult.success("上班打卡执行完成", true);
            case EVENING:
                manager.doEveningCheckIn();
                return TaskResult.success("下班打卡执行完成", true);
            case MAKEUP:
                manager.doEveningMakeUpCheck(makeupHour);
                return TaskResult.success("下班补卡执行完成", true);
            case KEEP_ALIVE:
                manager.keepAlive();
                return TaskResult.success("保活执行完成", true);
            default:
                return TaskResult.failure("未知的打卡类型: " + type);
        }
    }

    @Override
    protected void handleResult(TaskResult<Boolean> result) {
        if (!result.isSuccess()) {
            AppLogger.log(getTaskName() + " 失败: " + result.getMessage());
        }
    }

    @Override
    protected String getTaskName() {
        switch (type) {
            case MORNING:
                return "上班打卡";
            case EVENING:
                return "下班打卡";
            case MAKEUP:
                return "下班补卡";
            case KEEP_ALIVE:
                return "保活";
            default:
                return "打卡任务";
        }
    }
}
