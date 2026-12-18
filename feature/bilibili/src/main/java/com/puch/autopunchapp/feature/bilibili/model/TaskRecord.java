package com.puch.autopunchapp.feature.bilibili.model;

/**
 * B站任务执行记录
 */
public class TaskRecord {
    public final String taskName;
    public final boolean success;
    public final String message;

    public TaskRecord(String taskName, boolean success, String message) {
        this.taskName = taskName;
        this.success = success;
        this.message = message;
    }
}
