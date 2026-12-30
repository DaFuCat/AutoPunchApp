package com.puch.autopunchapp.core.health;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class TaskHealthPolicyTest {

    @Test
    public void aggregate_allSuccessful() {
        TaskRunReport report = TaskHealthPolicy.aggregate("贴吧签到", 5, 5, "");

        assertEquals(AutomationHealthStore.Status.SUCCESS, report.getStatus());
        assertEquals("全部成功（5/5）", report.getSummary());
        assertEquals("", report.getFailureReason());
        assertTrue(report.isSuccessful());
    }

    @Test
    public void aggregate_partialSuccessKeepsFailureReason() {
        TaskRunReport report = TaskHealthPolicy.aggregate("B站任务", 4, 3, "每日任务：Cookie 失效");

        assertEquals(AutomationHealthStore.Status.PARTIAL, report.getStatus());
        assertEquals("部分成功（3/4）", report.getSummary());
        assertEquals("每日任务：Cookie 失效", report.getFailureReason());
        assertFalse(report.isSuccessful());
    }

    @Test
    public void aggregate_allFailedUsesActionableReason() {
        TaskRunReport report = TaskHealthPolicy.aggregate("贴吧签到", 2, 0, "");

        assertEquals(AutomationHealthStore.Status.FAILED, report.getStatus());
        assertEquals("全部失败（0/2）", report.getSummary());
        assertEquals("部分项目执行失败，请查看运行日志", report.getFailureReason());
        assertFalse(report.isSuccessful());
    }

    @Test
    public void aggregate_noExecutableItemsIsSkipped() {
        TaskRunReport report = TaskHealthPolicy.aggregate("B站任务", 0, 0, "");

        assertEquals(AutomationHealthStore.Status.SKIPPED, report.getStatus());
        assertEquals("没有可执行的B站任务", report.getSummary());
        assertTrue(report.isSuccessful());
    }

    @Test
    public void aggregate_clampsInvalidCounts() {
        assertEquals("全部成功（2/2）",
                TaskHealthPolicy.aggregate("任务", 2, 9, "").getSummary());
        assertEquals("全部失败（0/2）",
                TaskHealthPolicy.aggregate("任务", 2, -1, "失败").getSummary());
    }

    @Test
    public void joinReasons_deduplicatesAndLimitsOutput() {
        String joined = TaskHealthPolicy.joinReasons(Arrays.asList(
                "  每日任务：Cookie 失效 ", "每日任务：Cookie 失效",
                "分享任务失败", "直播任务失败", "漫画任务失败", ""));

        assertEquals("每日任务：Cookie 失效；分享任务失败；直播任务失败；另 1 项失败", joined);
        assertEquals("", TaskHealthPolicy.joinReasons(Collections.emptyList()));
        assertEquals("", TaskHealthPolicy.joinReasons(null));
    }

    @Test
    public void taskRunReport_failureAlwaysHasReason() {
        TaskRunReport report = TaskRunReport.failed(" ");

        assertEquals(AutomationHealthStore.Status.FAILED, report.getStatus());
        assertEquals("执行失败", report.getSummary());
        assertEquals("任务执行失败，请查看运行日志", report.getFailureReason());
        assertFalse(report.isSuccessful());
    }

    @Test
    public void skippedIsNeutralSuccessForTaskResultMapping() {
        TaskRunReport report = TaskRunReport.skipped("周末无需打卡");

        assertEquals(AutomationHealthStore.Status.SKIPPED, report.getStatus());
        assertTrue(report.isSuccessful());
        assertEquals("周末无需打卡", report.getSummary());
    }
}
