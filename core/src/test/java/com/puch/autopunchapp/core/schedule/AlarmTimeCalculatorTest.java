package com.puch.autopunchapp.core.schedule;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;

public class AlarmTimeCalculatorTest {

    private static final ZoneOffset UTC = ZoneOffset.UTC;
    private static final int SALT = 1101;

    private static long utc(int year, int month, int day, int hour, int minute, int second) {
        return LocalDateTime.of(year, month, day, hour, minute, second)
                .toInstant(UTC).toEpochMilli();
    }

    @Test
    public void beforeWindow_schedulesTodayInsideWindow_andStaysStable() {
        long now = utc(2026, 12, 27, 7, 0, 0);
        long first = AlarmTimeCalculator.nextDailyTrigger(now, 8, 30 * 60, SALT, UTC);

        assertTrue(first > now);
        assertTrue(first >= utc(2026, 12, 27, 8, 0, 0));
        assertTrue(first < utc(2026, 12, 27, 8, 30, 0));

        // 同一天稍后重新计算（例如应用回到前台）仍应得到相同的时间。
        assertEquals(first, AlarmTimeCalculator.nextDailyTrigger(now + 60_000, 8, 30 * 60, SALT, UTC));
        assertEquals(first, AlarmTimeCalculator.nextDailyTrigger(first - 1, 8, 30 * 60, SALT, UTC));
    }

    @Test
    public void afterTrigger_rollsToNextDay_andDoesNotRepeatSameDay() {
        long first = AlarmTimeCalculator.nextDailyTrigger(
                utc(2026, 12, 27, 7, 0, 0), 8, 30 * 60, SALT, UTC);

        long next = AlarmTimeCalculator.nextDailyTrigger(first, 8, 30 * 60, SALT, UTC);
        ZonedDateTime nextTime = Instant.ofEpochMilli(next).atZone(UTC);

        assertEquals(2026, nextTime.getYear());
        assertEquals(12, nextTime.getMonthValue());
        assertEquals(28, nextTime.getDayOfMonth());
        assertEquals(8, nextTime.getHour());
        assertTrue(next > first);

        // 触发后、下一轮之前多次重新计算，结果都不会漂移。
        assertEquals(next, AlarmTimeCalculator.nextDailyTrigger(first + 1, 8, 30 * 60, SALT, UTC));
        assertEquals(next, AlarmTimeCalculator.nextDailyTrigger(next - 1, 8, 30 * 60, SALT, UTC));
    }

    @Test
    public void fixedWindow_schedulesAtExactHour_andRenewsDaily() {
        long now = utc(2026, 12, 27, 12, 0, 0);
        long first = AlarmTimeCalculator.nextDailyTrigger(now, 19, 1, 1200, UTC);
        long next = AlarmTimeCalculator.nextDailyTrigger(first, 19, 1, 1200, UTC);

        assertEquals(utc(2026, 12, 27, 19, 0, 0), first);
        assertEquals(utc(2026, 12, 28, 19, 0, 0), next);
    }

    @Test
    public void configuredWindows_alwaysStayWithinTheirDailyBounds() {
        int[][] windows = {
                {8, 30 * 60, 1101},
                {18, 6 * 60, 1102},
                {7, 60 * 60, 2101},
                {8, 60 * 60, 3101},
                {8, 60 * 60, 4101},
        };
        long now = utc(2026, 1, 1, 0, 0, 0);

        for (int[] window : windows) {
            long trigger = AlarmTimeCalculator.nextDailyTrigger(now, window[0], window[1], window[2], UTC);
            ZonedDateTime local = Instant.ofEpochMilli(trigger).atZone(UTC);
            long windowStart = utc(2026, 1, 1, window[0], 0, 0);
            long windowEnd = windowStart + window[1] * 1000L;

            assertTrue(trigger >= windowStart);
            assertTrue(trigger < windowEnd);
            assertEquals(window[0], local.getHour());
        }
    }

    @Test
    public void invalidArguments_areRejected() {
        long now = utc(2026, 12, 27, 7, 0, 0);
        assertThrows(IllegalArgumentException.class,
                () -> AlarmTimeCalculator.nextDailyTrigger(now, 24, 60, SALT, UTC));
        assertThrows(IllegalArgumentException.class,
                () -> AlarmTimeCalculator.nextDailyTrigger(now, 8, 0, SALT, UTC));
        assertThrows(NullPointerException.class,
                () -> AlarmTimeCalculator.nextDailyTrigger(now, 8, 60, SALT, null));
    }

    @Test
    public void intervalTrigger_alignsToFixedGrid_andIsStableBeforeBoundary() {
        long interval = 20 * 60 * 1000L;
        long now = utc(2026, 12, 27, 18, 6, 7);
        long first = AlarmTimeCalculator.nextIntervalTrigger(now, interval);

        assertEquals(utc(2026, 12, 27, 18, 20, 0), first);
        // 应用在边界前反复回到前台，不应把下一次保活不断向后顺延。
        assertEquals(first, AlarmTimeCalculator.nextIntervalTrigger(now + 60_000, interval));
        assertEquals(first, AlarmTimeCalculator.nextIntervalTrigger(first - 1, interval));
    }

    @Test
    public void intervalTrigger_afterBoundaryMovesToNextInterval() {
        long interval = 20 * 60 * 1000L;
        long boundary = utc(2026, 12, 27, 18, 20, 0);

        assertEquals(utc(2026, 12, 27, 18, 40, 0),
                AlarmTimeCalculator.nextIntervalTrigger(boundary, interval));
        assertEquals(utc(2026, 12, 27, 18, 40, 0),
                AlarmTimeCalculator.nextIntervalTrigger(boundary + 1, interval));
    }

    @Test
    public void intervalTrigger_rejectsNonPositiveInterval() {
        assertThrows(IllegalArgumentException.class,
                () -> AlarmTimeCalculator.nextIntervalTrigger(1000L, 0L));
        assertThrows(IllegalArgumentException.class,
                () -> AlarmTimeCalculator.nextIntervalTrigger(1000L, -1L));
    }
}
