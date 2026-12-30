package com.puch.autopunchapp.core.base;

import android.content.Context;

import com.puch.autopunchapp.core.health.AutomationHealthStore;
import com.puch.autopunchapp.core.health.TaskRunReport;
import com.puch.autopunchapp.core.util.AppLogger;

/**
 * 自动任务抽象基类（模板方法模式）
 * 定义定时任务的通用执行流程：prepare → doExecute → handleResult → cleanup
 * 子类只需实现变化的部分，不变的部分由基类固化
 */
public abstract class AutoTask<T> {

    protected TaskResult<T> result;
    private String healthTriggerSource = AutomationHealthStore.TRIGGER_MANUAL;

    public TaskResult<T> getResult() {
        return result;
    }

    /**
     * 标记本次执行的来源：自动调度、手动触发或健康面板测试。
     */
    public AutoTask<T> setHealthTriggerSource(String triggerSource) {
        this.healthTriggerSource = triggerSource;
        return this;
    }

    /**
     * 模板方法：定义任务执行的固定流程，子类不可覆盖
     */
    public final void execute() {
        Context healthContext = getHealthContext();
        String healthTaskId = getHealthTaskId();
        boolean trackHealth = healthContext != null && healthTaskId != null;
        if (trackHealth) {
            AutomationHealthStore.recordStarted(healthContext, healthTaskId, healthTriggerSource);
        }
        try {
            AppLogger.log(getTaskName() + " 开始执行");

            if (!prepare()) {
                AppLogger.log(getTaskName() + " 准备阶段失败，跳过执行");
                recordHealth(healthContext, healthTaskId, trackHealth,
                        TaskRunReport.failed(getHealthPreparationFailureReason()));
                return;
            }

            result = doExecute();
            recordHealth(healthContext, healthTaskId, trackHealth, describeHealthResult(result));

            if (result != null) {
                handleResult(result);
            }
        } catch (Exception e) {
            AppLogger.log(getTaskName() + " 执行异常: " + e.getMessage());
            String message = e.getMessage();
            recordHealth(healthContext, healthTaskId, trackHealth,
                    TaskRunReport.failed(message == null || message.trim().isEmpty()
                            ? e.getClass().getSimpleName() : message));
            onException(e);
        } finally {
            cleanup();
            AppLogger.log(getTaskName() + " 执行结束");
        }
    }

    private void recordHealth(Context context, String taskId, boolean enabled, TaskRunReport report) {
        if (enabled) {
            AutomationHealthStore.recordFinished(context, taskId, report, healthTriggerSource);
        }
    }

    /**
     * 需要写入自动化健康记录时，返回可用的应用上下文；默认不记录。
     */
    protected Context getHealthContext() {
        return null;
    }

    /**
     * 需要写入自动化健康记录时，返回对应任务 ID；默认不记录。
     */
    protected String getHealthTaskId() {
        return null;
    }

    /**
     * 准备阶段失败的面向用户原因。
     */
    protected String getHealthPreparationFailureReason() {
        return "运行前检查未通过，请检查任务配置";
    }

    /**
     * 将通用 TaskResult 映射为健康结果。子类可覆盖以识别部分成功或跳过。
     */
    protected TaskRunReport describeHealthResult(TaskResult<T> result) {
        if (result == null) {
            return TaskRunReport.failed("任务未返回结果");
        }
        if (result.isSuccess()) {
            String summary = result.getMessage();
            return TaskRunReport.success(summary == null || summary.trim().isEmpty()
                    ? "执行成功" : summary);
        }
        return TaskRunReport.failed(result.getMessage());
    }

    /**
     * 准备阶段：检查配置、鉴权等
     *
     * @return true 表示准备就绪，可以继续执行
     */
    protected abstract boolean prepare();

    /**
     * 执行核心业务逻辑
     *
     * @return 任务执行结果
     */
    protected abstract TaskResult<T> doExecute();

    /**
     * 处理执行结果：记录日志、更新UI、发送通知等
     */
    protected abstract void handleResult(TaskResult<T> result);

    /**
     * 清理阶段：释放资源、重置状态等
     */
    protected void cleanup() {
        // 默认空实现，子类按需覆盖
    }

    /**
     * 异常处理：子类可覆盖以自定义异常处理逻辑
     */
    protected void onException(Exception e) {
        AppLogger.log(getTaskName() + " 异常: " + e.getMessage());
    }

    /**
     * 获取任务名称，用于日志输出
     */
    protected abstract String getTaskName();
}
