package com.pulseroutines.app.focusin.domain

import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ActiveWindow(
    val rule: BlockRule,
    val startMillis: Long,
    val endMillis: Long
) {
    fun progress(nowMillis: Long): Float {
        val total = (endMillis - startMillis).coerceAtLeast(1L)
        val elapsed = (nowMillis - startMillis).coerceIn(0L, total)
        return elapsed.toFloat() / total.toFloat()
    }

    fun remainingMillis(nowMillis: Long): Long = (endMillis - nowMillis).coerceAtLeast(0L)
}

object ScheduleTimeEvaluator {

    const val FIVE_MIN_BYPASS_MILLIS: Long = 5L * 60L * 1000L

    private val time12Formatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())

    fun getActiveWindow(
        rule: BlockRule,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ActiveWindow? {
        if (!rule.isEnabled || rule.daysOfWeek.isEmpty()) {
            return null
        }
        if (rule.blockedPackages.isEmpty() && rule.blockedSystemFeatures.isEmpty()) {
            return null
        }

        val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val today = nowZdt.toLocalDate()
        val nowMinute = nowZdt.hour * 60 + nowZdt.minute
        val startTime = minuteToLocalTime(rule.startMinuteOfDay)
        val endTime = minuteToLocalTime(rule.endMinuteOfDay)

        return when {
            rule.isFullDay -> {
                if (today.dayOfWeek.value in rule.daysOfWeek) {
                    val startZdt = today.atTime(startTime).atZone(zoneId)
                    val endZdt = today.plusDays(1).atTime(startTime).atZone(zoneId)
                    ActiveWindow(rule, startZdt.toInstant().toEpochMilli(), endZdt.toInstant().toEpochMilli())
                } else null
            }

            rule.isOvernight -> {
                val todayIso = today.dayOfWeek.value
                val yesterdayIso = today.minusDays(1).dayOfWeek.value
                when {
                    nowMinute >= rule.startMinuteOfDay && todayIso in rule.daysOfWeek -> {
                        val startZdt = today.atTime(startTime).atZone(zoneId)
                        val endZdt = today.plusDays(1).atTime(endTime).atZone(zoneId)
                        ActiveWindow(rule, startZdt.toInstant().toEpochMilli(), endZdt.toInstant().toEpochMilli())
                    }
                    nowMinute < rule.endMinuteOfDay && yesterdayIso in rule.daysOfWeek -> {
                        val startZdt = today.minusDays(1).atTime(startTime).atZone(zoneId)
                        val endZdt = today.atTime(endTime).atZone(zoneId)
                        ActiveWindow(rule, startZdt.toInstant().toEpochMilli(), endZdt.toInstant().toEpochMilli())
                    }
                    else -> null
                }
            }

            else -> {
                if (today.dayOfWeek.value in rule.daysOfWeek &&
                    nowMinute >= rule.startMinuteOfDay &&
                    nowMinute < rule.endMinuteOfDay
                ) {
                    val startZdt = today.atTime(startTime).atZone(zoneId)
                    val endZdt = today.atTime(endTime).atZone(zoneId)
                    ActiveWindow(rule, startZdt.toInstant().toEpochMilli(), endZdt.toInstant().toEpochMilli())
                } else null
            }
        }
    }

    fun isActive(rule: BlockRule, nowMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Boolean =
        getActiveWindow(rule, nowMillis, zoneId) != null

    /**
     * Any running schedule is locked from Edit / Delete / Disable regardless of strictMode.
     */
    fun isScheduleRunning(rule: BlockRule, nowMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Boolean =
        getActiveWindow(rule, nowMillis, zoneId) != null

    fun getStrictLockWindow(rule: BlockRule, nowMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): ActiveWindow? {
        if (!rule.strictMode) return null
        return getActiveWindow(rule, nowMillis, zoneId)
    }

    fun isStrictlyLocked(rule: BlockRule, nowMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Boolean =
        getStrictLockWindow(rule, nowMillis, zoneId) != null

    fun hasAnyActiveStrictLock(rules: List<BlockRule>, nowMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Boolean =
        rules.any { isStrictlyLocked(it, nowMillis, zoneId) }

    fun hasAnyRunningRule(rules: List<BlockRule>, nowMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Boolean =
        rules.any { isScheduleRunning(it, nowMillis, zoneId) }

    /**
     * Returns active blocking windows for a package, EXCLUDING rules currently in their one-time 5-min bypass.
     */
    fun getActiveWindowsForPackage(
        rules: List<BlockRule>,
        packageName: String,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<ActiveWindow> = rules
        .filter { packageName in it.blockedPackages }
        .mapNotNull { rule ->
            val window = getActiveWindow(rule, nowMillis, zoneId) ?: return@mapNotNull null
            if (rule.isBypassActiveForWindow(window.startMillis, nowMillis)) return@mapNotNull null
            window
        }
        .sortedByDescending { it.endMillis }

    /**
     * Returns the active bypass window if a rule is currently letting the user use its apps for 5 mins.
     */
    fun getActiveBypassUntil(rule: BlockRule, nowMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Long? {
        val window = getActiveWindow(rule, nowMillis, zoneId) ?: return null
        return if (rule.isBypassActiveForWindow(window.startMillis, nowMillis)) rule.bypassUntilMillis else null
    }

    /**
     * Collects all system feature block keys active right now (never waived during a 5-min app bypass).
     */
    fun getActiveBlockedSystemFeatures(
        rules: List<BlockRule>,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Set<String> {
        val out = LinkedHashSet<String>()
        for (rule in rules) {
            if (getActiveWindow(rule, nowMillis, zoneId) != null) {
                out.addAll(rule.blockedSystemFeatures)
                if (rule.strictMode) {
                    out.addAll(SystemBlockFeature.defaultStrictSet)
                }
            }
        }
        return out
    }

    fun getLatestActiveStrictUnlockMillis(
        rules: List<BlockRule>,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? = rules.mapNotNull { getStrictLockWindow(it, nowMillis, zoneId)?.endMillis }.maxOrNull()

    fun getLatestActiveRunningUnlockMillis(
        rules: List<BlockRule>,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? = rules.mapNotNull { getActiveWindow(it, nowMillis, zoneId)?.endMillis }.maxOrNull()

    fun minuteToLocalTime(minuteOfDay: Int): LocalTime {
        val clamped = minuteOfDay.coerceIn(0, 1439)
        return LocalTime.of(clamped / 60, clamped % 60)
    }

    fun formatMinuteOfDay(minuteOfDay: Int): String = minuteToLocalTime(minuteOfDay).format(time12Formatter)

    fun formatTimeRange(startMinute: Int, endMinute: Int): String =
        "${formatMinuteOfDay(startMinute)} – ${formatMinuteOfDay(endMinute)}"

    fun formatEpochTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val zdt: ZonedDateTime = Instant.ofEpochMilli(epochMillis).atZone(zoneId)
        return zdt.format(time12Formatter)
    }

    fun formatCountdown(remainingMillis: Long): String {
        val totalSeconds = (remainingMillis.coerceAtLeast(0L) + 999L) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.getDefault(), "%dh %02dm %02ds", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%02dm %02ds", minutes, seconds)
        }
    }

    fun formatShortDuration(durationMillis: Long): String {
        val totalMinutes = (durationMillis.coerceAtLeast(0L)) / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            minutes > 0 -> "${minutes}m"
            durationMillis > 0 -> "<1m"
            else -> "0m"
        }
    }

    fun formatDaysSummary(days: Set<Int>): String {
        val sorted = days.sorted()
        return when {
            sorted == listOf(1, 2, 3, 4, 5, 6, 7) -> "Every day"
            sorted == listOf(1, 2, 3, 4, 5) -> "Weekdays"
            sorted == listOf(6, 7) -> "Weekends"
            sorted.isEmpty() -> "No days"
            else -> sorted.joinToString(", ") { shortDayLabel(it) }
        }
    }

    fun shortDayLabel(isoDay: Int): String = when (isoDay) {
        1 -> "Mon"; 2 -> "Tue"; 3 -> "Wed"; 4 -> "Thu"; 5 -> "Fri"; 6 -> "Sat"; 7 -> "Sun"; else -> "?"
    }

    fun startOfTodayMillis(nowMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Long {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        return LocalDateTime.of(today, LocalTime.MIDNIGHT).atZone(zoneId).toInstant().toEpochMilli()
    }
}
