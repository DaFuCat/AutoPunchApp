package com.puch.autopunchapp.core.health;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 将分项任务的成功数量与失败原因汇总成健康结果。
 */
public final class TaskHealthPolicy {

    private TaskHealthPolicy() {
    }

    /**
     * @param label         任务或分项名称，例如“贴吧签到”
     * @param total         实际执行的分项数
     * @param success       成功的分项数
     * @param failureReason 失败分项的简要原因
     */
    public static TaskRunReport aggregate(String label, int total, int success, String failureReason) {
        if (total <= 0) {
            return TaskRunReport.skipped("没有可执行的" + label);
        }
        int safeSuccess = Math.max(0, Math.min(success, total));
        if (safeSuccess == total) {
            return TaskRunReport.success("全部成功（" + safeSuccess + "/" + total + "）");
        }
        String reason = failureReason == null || failureReason.trim().isEmpty()
                ? "部分项目执行失败，请查看运行日志" : failureReason.trim();
        if (safeSuccess == 0) {
            return TaskRunReport.failed("全部失败（0/" + total + "）", reason);
        }
        return TaskRunReport.partial("部分成功（" + safeSuccess + "/" + total + "）", reason);
    }

    /**
     * 合并去重后的失败原因，最多保留前三条，避免健康记录过长。
     */
    public static String joinReasons(List<String> reasons) {
        if (reasons == null || reasons.isEmpty()) {
            return "";
        }
        Set<String> distinct = new LinkedHashSet<>();
        for (String reason : reasons) {
            if (reason == null) {
                continue;
            }
            String cleaned = reason.trim().replaceAll("\\s+", " ");
            if (!cleaned.isEmpty()) {
                distinct.add(cleaned);
            }
        }
        if (distinct.isEmpty()) {
            return "";
        }
        List<String> values = new ArrayList<>(distinct);
        StringBuilder builder = new StringBuilder();
        int limit = Math.min(3, values.size());
        for (int i = 0; i < limit; i++) {
            if (i > 0) {
                builder.append("；");
            }
            builder.append(values.get(i));
        }
        if (values.size() > limit) {
            builder.append("；另 ").append(values.size() - limit).append(" 项失败");
        }
        return builder.toString();
    }
}
