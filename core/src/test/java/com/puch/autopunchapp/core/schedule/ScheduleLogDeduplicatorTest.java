package com.puch.autopunchapp.core.schedule;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ScheduleLogDeduplicatorTest {

    @Test
    public void sameKeyAndSignature_isLoggedOnlyOnce() {
        ScheduleLogDeduplicator deduplicator = new ScheduleLogDeduplicator();
        long trigger = 1_800_000_000_000L;

        assertTrue(deduplicator.shouldLog("tieba", trigger));
        assertFalse(deduplicator.shouldLog("tieba", trigger));
        assertFalse(deduplicator.shouldLog("tieba", trigger));
    }

    @Test
    public void changedTriggerTime_isLoggedAgain() {
        ScheduleLogDeduplicator deduplicator = new ScheduleLogDeduplicator();
        long firstDay = 1_800_000_000_000L;
        long nextDay = firstDay + 24 * 60 * 60 * 1000L;

        assertTrue(deduplicator.shouldLog("tieba", firstDay));
        assertFalse(deduplicator.shouldLog("tieba", firstDay));
        assertTrue(deduplicator.shouldLog("tieba", nextDay));
        assertFalse(deduplicator.shouldLog("tieba", nextDay));
    }

    @Test
    public void differentKeys_areDedupedIndependently() {
        ScheduleLogDeduplicator deduplicator = new ScheduleLogDeduplicator();
        long trigger = 1_800_000_000_000L;

        assertTrue(deduplicator.shouldLog("tieba", trigger));
        assertTrue(deduplicator.shouldLog("bilibili", trigger));
        assertFalse(deduplicator.shouldLog("tieba", trigger));
        assertFalse(deduplicator.shouldLog("bilibili", trigger));
    }

    @Test
    public void forgetAndForgetByPrefix_allowNextScheduleToBeLogged() {
        ScheduleLogDeduplicator deduplicator = new ScheduleLogDeduplicator();
        long trigger = 1_800_000_000_000L;

        assertTrue(deduplicator.shouldLog("checkin:morning", trigger));
        assertTrue(deduplicator.shouldLog("checkin:evening", trigger));
        assertTrue(deduplicator.shouldLog("tieba", trigger));

        deduplicator.forgetByPrefix("checkin");
        assertTrue(deduplicator.shouldLog("checkin:morning", trigger));
        assertTrue(deduplicator.shouldLog("checkin:evening", trigger));
        // 其他任务前缀不受影响。
        assertFalse(deduplicator.shouldLog("tieba", trigger));

        deduplicator.forget("tieba");
        assertTrue(deduplicator.shouldLog("tieba", trigger));
    }

    @Test
    public void clear_forcesNextScheduleToBeLogged() {
        ScheduleLogDeduplicator deduplicator = new ScheduleLogDeduplicator();
        long trigger = 1_800_000_000_000L;

        assertTrue(deduplicator.shouldLog("tieba", trigger));
        deduplicator.clear();
        assertTrue(deduplicator.shouldLog("tieba", trigger));
        assertFalse(deduplicator.shouldLog("tieba", trigger));
    }

    @Test
    public void permissionMissingAndRestored_canBeLoggedOnceEach() {
        ScheduleLogDeduplicator deduplicator = new ScheduleLogDeduplicator();
        long missing = -1L;

        assertTrue(deduplicator.shouldLog("permission:missing", missing));
        assertFalse(deduplicator.shouldLog("permission:missing", missing));

        // 权限恢复时调度器会清空状态，随后重新记录下一次预约。
        deduplicator.clear();
        assertTrue(deduplicator.shouldLog("tieba", 1_800_000_000_000L));

        // 再次进入缺失状态时仍应重新提示一次。
        deduplicator.clear();
        assertTrue(deduplicator.shouldLog("permission:missing", missing));
        assertFalse(deduplicator.shouldLog("permission:missing", missing));
    }
}
