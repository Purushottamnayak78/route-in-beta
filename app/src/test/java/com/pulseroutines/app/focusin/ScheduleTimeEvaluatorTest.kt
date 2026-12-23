package com.pulseroutines.app.focusin

import com.pulseroutines.app.focusin.domain.BlockRule
import com.pulseroutines.app.focusin.domain.ScheduleTimeEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class ScheduleTimeEvaluatorTest {

    private val utc = ZoneId.of("UTC")

    private fun ms(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(year, month, day, hour, minute).atZone(utc).toInstant().toEpochMilli()

    private fun instagramNightRule(
        days: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7),
        enabled: Boolean = true,
        strict: Boolean = true
    ) = BlockRule(
        id = 1L,
        name = "Night Detox",
        blockedPackages = setOf("com.instagram.android"),
        startMinuteOfDay = 19 * 60,
        endMinuteOfDay = 7 * 60,
        daysOfWeek = days,
        isEnabled = enabled,
        strictMode = strict
    )

    @Test
    fun overnightRule_blocksFromExact7PmThrough659Am_andUnlocksAt7Am() {
        val rule = instagramNightRule()

        assertFalse(ScheduleTimeEvaluator.isActive(rule, ms(2026, 12, 22, 18, 59), utc))
        assertTrue(ScheduleTimeEvaluator.isActive(rule, ms(2026, 12, 22, 19, 0), utc))
        assertTrue(ScheduleTimeEvaluator.isActive(rule, ms(2026, 12, 22, 23, 59), utc))
        assertTrue(ScheduleTimeEvaluator.isActive(rule, ms(2026, 12, 23, 0, 0), utc))
        assertTrue(ScheduleTimeEvaluator.isActive(rule, ms(2026, 12, 23, 3, 30), utc))
        assertTrue(ScheduleTimeEvaluator.isActive(rule, ms(2026, 12, 23, 6, 59), utc))
        assertFalse(ScheduleTimeEvaluator.isActive(rule, ms(2026, 12, 23, 7, 0), utc))
        assertFalse(ScheduleTimeEvaluator.isActive(rule, ms(2026, 12, 23, 12, 0), utc))
    }

    @Test
    fun overnightRule_setsExactStartAndEndWindowBoundaries() {
        val rule = instagramNightRule()
        // Wednesday 02:15 AM should resolve to Tue 19:00 -> Wed 07:00
        val window = ScheduleTimeEvaluator.getActiveWindow(rule, ms(2026, 12, 23, 2, 15), utc)
        assertNotNull(window)
        assertEquals(ms(2026, 12, 22, 19, 0), window!!.startMillis)
        assertEquals(ms(2026, 12, 23, 7, 0), window.endMillis)
    }

    @Test
    fun overnightWeekdayRule_blocksSaturdayEarlyMorning_butNotMondayEarlyMorning() {
        val rule = instagramNightRule(days = setOf(1, 2, 3, 4, 5))
        // 2026-12-25 is Friday, 2026-12-26 is Saturday, 2026-12-28 is Monday
        assertTrue(ScheduleTimeEvaluator.isActive(rule, ms(2026, 12, 26, 2, 0), utc))
        assertFalse(ScheduleTimeEvaluator.isActive(rule, ms(2026, 12, 26, 19, 0), utc))
        assertFalse(ScheduleTimeEvaluator.isActive(rule, ms(2026, 12, 28, 2, 0), utc))
        assertTrue(ScheduleTimeEvaluator.isActive(rule, ms(2026, 12, 28, 19, 0), utc))
    }

    @Test
    fun sameDayRule_blocksOnlyInsideRange() {
        val rule = BlockRule(
            id = 2L,
            name = "Work Focus",
            blockedPackages = setOf("com.google.android.youtube"),
            startMinuteOfDay = 9 * 60,
            endMinuteOfDay = 17 * 60,
            daysOfWeek = setOf(1, 2, 3, 4, 5),
            isEnabled = true,
            strictMode = true
        )
        assertFalse(ScheduleTimeEvaluator.isActive(rule, ms(2026, 12, 22, 8, 59), utc))
        assertTrue(ScheduleTimeEvaluator.isActive(rule, ms(2026, 12, 22, 9, 0), utc))
        assertTrue(ScheduleTimeEvaluator.isActive(rule, ms(2026, 12, 22, 16, 59), utc))
        assertFalse(ScheduleTimeEvaluator.isActive(rule, ms(2026, 12, 22, 17, 0), utc))
    }

    @Test
    fun strictLock_onlyAppliesWhenStrictModeAndActive() {
        val strictRule = instagramNightRule(strict = true)
        val flexibleRule = instagramNightRule(strict = false)
        val disabledRule = instagramNightRule(enabled = false, strict = true)

        val lockedTime = ms(2026, 12, 22, 21, 0)
        assertTrue(ScheduleTimeEvaluator.isStrictlyLocked(strictRule, lockedTime, utc))
        assertFalse(ScheduleTimeEvaluator.isStrictlyLocked(flexibleRule, lockedTime, utc))
        assertFalse(ScheduleTimeEvaluator.isStrictlyLocked(disabledRule, lockedTime, utc))
        assertNull(ScheduleTimeEvaluator.getActiveWindow(disabledRule, lockedTime, utc))
    }

    @Test
    fun latestActiveStrictUnlockMillis_returnsFurthestStrictEndTime() {
        val ruleShort = instagramNightRule(strict = true) // 19:00 -> 07:00
        val ruleLong = BlockRule(
            id = 3L,
            name = "Full Day Detox",
            blockedPackages = setOf("com.instagram.android"),
            startMinuteOfDay = 20 * 60,
            endMinuteOfDay = 20 * 60,
            daysOfWeek = setOf(1, 2, 3, 4, 5, 6, 7),
            isEnabled = true,
            strictMode = true
        )
        val now = ms(2026, 12, 22, 21, 0)
        assertEquals(
            ms(2026, 12, 23, 20, 0),
            ScheduleTimeEvaluator.getLatestActiveStrictUnlockMillis(listOf(ruleShort, ruleLong), now, utc)
        )
        assertEquals("Every day", ScheduleTimeEvaluator.formatDaysSummary(setOf(1, 2, 3, 4, 5, 6, 7)))
        assertEquals("Weekdays", ScheduleTimeEvaluator.formatDaysSummary(setOf(1, 2, 3, 4, 5)))
    }

    @Test
    fun countdownFormatting_formatsHoursAndMinutesCleanly() {
        assertEquals("2h 05m 03s", ScheduleTimeEvaluator.formatCountdown((2 * 3600 + 5 * 60 + 3) * 1000L))
        assertEquals("04m 09s", ScheduleTimeEvaluator.formatCountdown((4 * 60 + 9) * 1000L))
        assertEquals("1h 30m", ScheduleTimeEvaluator.formatShortDuration(90 * 60_000L))
    }
}
