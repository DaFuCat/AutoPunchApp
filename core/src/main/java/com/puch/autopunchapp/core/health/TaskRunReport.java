package com.puch.autopunchapp.core.health;

/**
 * 一次自动任务的最终健康结果。
 */
public final class TaskRunReport {

    private final AutomationHealthStore.Status status;
    private final String summary;
    private final String failureReason;

    private TaskRunReport(AutomationHealthStore.Status status, String summary, String failureReason) {
        this.status = status;
        this.summary = summary != null ? summary : "";
        this.failureReason = failureReason != null ? failureReason : "";
    }

    public static TaskRunReport success(String summary) {
        return new TaskRunReport(AutomationHealthStore.Status.SUCCESS, summary, "");
    }

    public static TaskRunReport partial(String summary, String failureReason) {
        return new TaskRunReport(AutomationHealthStore.Status.PARTIAL, summary, failureReason);
    }

    public static TaskRunReport skipped(String summary) {
        return new TaskRunReport(AutomationHealthStore.Status.SKIPPED, summary, "");
    }

    public static TaskRunReport failed(String failureReason) {
        return failed("执行失败", failureReason);
    }

    public static TaskRunReport failed(String summary, String failureReason) {
        String reason = failureReason == null || failureReason.trim().isEmpty()
                ? "任务执行失败，请查看运行日志" : failureReason;
        return new TaskRunReport(AutomationHealthStore.Status.FAILED, summary, reason);
    }

    public AutomationHealthStore.Status getStatus() {
        return status;
    }

    public String getSummary() {
        return summary;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public boolean isSuccessful() {
        return status == AutomationHealthStore.Status.SUCCESS
                || status == AutomationHealthStore.Status.SKIPPED;
    }
}
