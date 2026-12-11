package com.puch.autopunchapp.core.base;

import com.puch.autopunchapp.core.util.AppLogger;

/**
 * 自动任务抽象基类（模板方法模式）
 * 定义定时任务的通用执行流程：prepare → doExecute → handleResult → cleanup
 * 子类只需实现变化的部分，不变的部分由基类固化
 */
public abstract class AutoTask<T> {

    protected TaskResult<T> result;

    public TaskResult<T> getResult() {
        return result;
    }

    /**
     * 模板方法：定义任务执行的固定流程，子类不可覆盖
     */
    public final void execute() {
        try {
            AppLogger.log(getTaskName() + " 开始执行");

            if (!prepare()) {
                AppLogger.log(getTaskName() + " 准备阶段失败，跳过执行");
                return;
            }

            result = doExecute();

            if (result != null) {
                handleResult(result);
            }
        } catch (Exception e) {
            AppLogger.log(getTaskName() + " 执行异常: " + e.getMessage());
            onException(e);
        } finally {
            cleanup();
            AppLogger.log(getTaskName() + " 执行结束");
        }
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
