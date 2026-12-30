package com.puch.autopunchapp.system.receiver;

import com.puch.autopunchapp.core.health.AutomationHealthStore;
import com.puch.autopunchapp.core.permission.TaskPermissionHelper;
import com.puch.autopunchapp.core.util.AlarmScheduler;
import com.puch.autopunchapp.core.util.AppLogger;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
public class BootReceiver extends BroadcastReceiver {
    private static final String TAG = "BootReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            AppLogger.log(TAG + ": 开机完成，开始恢复自动任务");
            if (!AlarmScheduler.hasEnabledAutoTasks(context)) {
                AutomationHealthStore.recordBootRecovery(context,
                        AutomationHealthStore.Status.SKIPPED, "未启用自动任务");
                return;
            }
            if (!TaskPermissionHelper.canScheduleExactAlarms(context)) {
                AutomationHealthStore.recordBootRecovery(context,
                        AutomationHealthStore.Status.FAILED, "缺少精确闹钟权限，未能重新预约");
                AppLogger.log(TAG + ": 开机恢复失败，缺少精确闹钟权限");
                return;
            }
            AlarmScheduler.rescheduleEnabledTasks(context);
            AutomationHealthStore.recordBootRecovery(context,
                    AutomationHealthStore.Status.SUCCESS, "开机后已重新预约自动任务");
            AppLogger.log(TAG + ": 开机后已重新预约自动任务");
        }
    }
}
