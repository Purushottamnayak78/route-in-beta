package com.pulseroutines.app.focusin

import com.pulseroutines.app.focusin.domain.BlockRule
import com.pulseroutines.app.focusin.domain.ScheduleTimeEvaluator
import com.pulseroutines.app.focusin.domain.SystemBlockFeature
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
        strict: Boolean = true,
        allowBypass: Boolean = false,
        bypassUsedStart: Long = 0L,
        bypassUntil: Long = 0L,
        systemFeatures: Set<String> = emptySet()
    ) = BlockRule(
        id = 1L,
        name = "Night Detox",
        blockedPackages = setOf("com.instagram.android"),
        startMinuteOfDay = 19 * 60,
        endMinuteOfDay = 7 * 60,
        daysOfWeek = days,
        isEnabled = enabled,
        strictMode = strict,
        allowFiveMinBypass = allowBypass,
        bypassUsedForWindowStart = bypassUsedStart,
        bypassUntilMillis = bypassUntil,
        blockedSystemFeatures = systemFeatures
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
        val window = ScheduleTimeEvaluator.getActiveWindow(rule, ms(2026, 12, 23, 2, 15), utc)
        assertNotNull(window)
        assertEquals(ms(2026, 12, 22, 19, 0), window!!.startMillis)
        assertEquals(ms(2026, 12, 23, 7, 0), window.endMillis)
    }

    @Test
    fun overnightWeekdayRule_blocksSaturdayEarlyMorning_butNotMondayEarlyMorning() {
        val rule = instagramNightRule(days = setOf(1, 2, 3, 4, 5))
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
    fun strictLock_andRunningLock_behaveCorrectly() {
        val strictRule = instagramNightRule(strict = true)
        val flexibleRule = instagramNightRule(strict = false)
        val disabledRule = instagramNightRule(enabled = false, strict = true)

        val lockedTime = ms(2026, 12, 22, 21, 0)
        assertTrue(ScheduleTimeEvaluator.isStrictlyLocked(strictRule, lockedTime, utc))
        assertFalse(ScheduleTimeEvaluator.isStrictlyLocked(flexibleRule, lockedTime, utc))
        // Even non-strict running schedules lock Edit/Delete/Disable while active!
        assertTrue(ScheduleTimeEvaluator.isScheduleRunning(flexibleRule, lockedTime, utc))
        assertFalse(ScheduleTimeEvaluator.isStrictlyLocked(disabledRule, lockedTime, utc))
        assertNull(ScheduleTimeEvaluator.getActiveWindow(disabledRule, lockedTime, utc))
    }

    @Test
    fun fiveMinBypass_allowsOncePerWindow_andKeepsSystemGuardsLocked() {
        val windowStart = ms(2026, 12, 22, 19, 0)
        val nowDuringPass = ms(2026, 12, 22, 21, 2)
        val passEnd = ms(2026, 12, 22, 21, 5)
        val rule = instagramNightRule(
            allowBypass = true,
            bypassUsedStart = windowStart,
            bypassUntil = passEnd,
            systemFeatures = setOf(SystemBlockFeature.PLAY_STORE.key, SystemBlockFeature.PACKAGE_INSTALLER.key)
        )

        // App is temporarily allowed during active 5-min pass
        assertTrue(ScheduleTimeEvaluator.getActiveWindowsForPackage(listOf(rule), "com.instagram.android", nowDuringPass, utc).isEmpty())
        assertFalse(rule.canUseBypassForWindow(windowStart, nowDuringPass))
        // System guards STAY active even during 5-min app bypass!
        val activeSys = ScheduleTimeEvaluator.getActiveBlockedSystemFeatures(listOf(rule), nowDuringPass, utc)
        assertTrue(SystemBlockFeature.PLAY_STORE.key in activeSys)
        assertTrue(SystemBlockFeature.PACKAGE_INSTALLER.key in activeSys)
        assertTrue(SystemBlockFeature.DEVICE_ADMIN_SETTINGS.key in activeSys)

        // Once 5 mins expire, app immediately re-locks and cannot use bypass again
        val afterPass = ms(2026, 12, 22, 21, 6)
        assertEquals(1, ScheduleTimeEvaluator.getActiveWindowsForPackage(listOf(rule), "com.instagram.android", afterPass, utc).size)
        assertFalse(rule.canUseBypassForWindow(windowStart, afterPass))
    }

    @Test
    fun latestActiveStrictUnlockMillis_returnsFurthestStrictEndTime() {
        val ruleShort = instagramNightRule(strict = true)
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
