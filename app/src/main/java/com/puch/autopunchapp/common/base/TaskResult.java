package com.puch.autopunchapp.common.base;

/**
 * 自动任务执行结果封装
 */
public class TaskResult<T> {
    private final boolean success;
    private final String message;
    private final T data;

    public TaskResult(boolean success, String message, T data) {
        this.success = success;
        this.message = message;
        this.data = data;
    }

    public static <T> TaskResult<T> success(String message, T data) {
        return new TaskResult<>(true, message, data);
    }

    public static <T> TaskResult<T> success(String message) {
        return new TaskResult<>(true, message, null);
    }

    public static <T> TaskResult<T> failure(String message) {
        return new TaskResult<>(false, message, null);
    }

    public static <T> TaskResult<T> failure(String message, T data) {
        return new TaskResult<>(false, message, data);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }
}
