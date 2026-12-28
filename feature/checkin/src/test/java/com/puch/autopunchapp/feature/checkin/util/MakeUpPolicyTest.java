package com.puch.autopunchapp.feature.checkin.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.puch.autopunchapp.feature.checkin.util.MakeUpPolicy.Decision;

import org.junit.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class MakeUpPolicyTest {

    @Test
    public void weekdayWithNoLocalCompletion_needsAttendanceQuery() {
        assertEquals(Decision.NEEDS_QUERY,
                MakeUpPolicy.precheck(DayOfWeek.MONDAY, true, false));
        assertEquals(Decision.NEEDS_QUERY,
                MakeUpPolicy.precheck(DayOfWeek.FRIDAY, true, false));
    }

    @Test
    public void disabledEveningCheckIn_skipsMakeUpBeforeQuery() {
        assertEquals(Decision.SKIP_DISABLED,
                MakeUpPolicy.precheck(DayOfWeek.MONDAY, false, false));
    }

    @Test
    public void weekend_skipsMakeUp() {
        assertEquals(Decision.SKIP_WEEKEND,
                MakeUpPolicy.precheck(DayOfWeek.SATURDAY, true, false));
        assertEquals(Decision.SKIP_WEEKEND,
                MakeUpPolicy.precheck(DayOfWeek.SUNDAY, true, false));
    }

    @Test
    public void localSuccessToday_skipsMakeUpWithoutQuery() {
        assertEquals(Decision.SKIP_LOCAL_SUCCESS,
                MakeUpPolicy.precheck(DayOfWeek.TUESDAY, true, true));
    }

    @Test
    public void queryFailure_neverTriggersMakeUp() {
        assertEquals(Decision.SKIP_QUERY_FAILED, MakeUpPolicy.afterQuery(null));
    }

    @Test
    public void existingEveningRecord_skipsMakeUp() {
        assertEquals(Decision.SKIP_ALREADY_CHECKED_IN, MakeUpPolicy.afterQuery(Boolean.TRUE));
    }

    @Test
    public void confirmedMissingEveningRecord_executesMakeUp() {
        assertEquals(Decision.EXECUTE, MakeUpPolicy.afterQuery(Boolean.FALSE));
    }

    @Test
    public void eveningPunchWindow_startsAtNoonAndOnlyCountsToday() {
        LocalDate today = LocalDate.of(2026, 12, 28);

        assertFalse(MakeUpPolicy.isEveningPunch(LocalDateTime.of(2026, 12, 28, 11, 59, 59), today));
        assertTrue(MakeUpPolicy.isEveningPunch(LocalDateTime.of(2026, 12, 28, 12, 0, 0), today));
        assertTrue(MakeUpPolicy.isEveningPunch(LocalDateTime.of(2026, 12, 28, 18, 5, 0), today));
        assertTrue(MakeUpPolicy.isEveningPunch(LocalDateTime.of(2026, 12, 28, 23, 59, 59), today));
    }

    @Test
    public void punchFromAnotherDay_isNotTreatedAsTodayEveningRecord() {
        LocalDate today = LocalDate.of(2026, 12, 28);

        assertFalse(MakeUpPolicy.isEveningPunch(LocalDateTime.of(2026, 12, 27, 18, 0, 0), today));
        assertFalse(MakeUpPolicy.isEveningPunch(LocalDateTime.of(2026, 12, 29, 18, 0, 0), today));
        // 昨天的 23:59 仍然是昨天的记录，不能因为日期变化被误判。
        assertFalse(MakeUpPolicy.isEveningPunch(LocalDateTime.of(2026, 12, 27, 23, 59, 59), today));
    }
}
