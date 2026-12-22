package com.pulseroutines.app.engine

import com.pulseroutines.app.domain.model.ConditionType
import com.pulseroutines.app.domain.model.MatchMode
import com.pulseroutines.app.domain.model.Routine
import com.pulseroutines.app.domain.model.RoutineCondition
import com.pulseroutines.app.security.CryptoVault
import java.time.Instant
import java.time.ZoneId

/**
 * Snapshot of current device state and triggering event evaluated against all
 * IF conditions of a [Routine] using ALL (AND) or ANY (OR) semantics.
 */
data class DeviceSnapshot(
    val eventType: ConditionType,
    val nowMillis: Long = System.currentTimeMillis(),
    val zoneId: ZoneId = ZoneId.systemDefault(),
    val isAndroidAutoConnected: Boolean = false,
    val bluetoothDeviceName: String = "",
    val bluetoothDeviceAddress: String = "",
    val isWifiConnected: Boolean = false,
    val wifiSsid: String = "",
    val isHeadphonesConnected: Boolean = false,
    val isCharging: Boolean = false,
    val batteryPercent: Int = 100,
    val isBatteryLowEvent: Boolean = false,
    /** 0 = silent, 1 = vibrate, 2 = normal */
    val ringerMode: Int = 2,
    val isScreenUnlocked: Boolean = true,
    val smsSender: String = "",
    val smsBody: String = "",
    val lightLux: Float = 100f,
    val magnetMicroTesla: Float = 45f,
    val sensorEventActive: Boolean = false
)

object TriggerMatcher {

    fun isCooldownElapsed(routine: Routine, nowMillis: Long): Boolean {
        val cooldownMs = routine.cooldownSeconds.coerceAtLeast(0) * 1000L
        return routine.lastTriggeredMillis <= 0L || (nowMillis - routine.lastTriggeredMillis) >= cooldownMs
    }

    /**
     * Evaluates a routine's entire Multi-IF condition list against [snapshot].
     * - In [MatchMode.ALL] mode, every condition must pass (and at least one condition must
     *   match the incoming event so unrelated broadcasts don't fire stale routines).
     * - In [MatchMode.ANY] mode, any condition matching the incoming event passes.
     */
    fun shouldTrigger(routine: Routine, snapshot: DeviceSnapshot): Boolean {
        if (!routine.isEnabled || routine.conditions.isEmpty() || routine.actions.isEmpty()) {
            return false
        }
        if (!isCooldownElapsed(routine, snapshot.nowMillis)) return false

        val hasEventCondition = routine.conditions.any { it.type == snapshot.eventType }
        if (!hasEventCondition) return false

        return when (routine.conditionMatchMode) {
            MatchMode.ALL -> routine.conditions.all { evaluateCondition(it, snapshot) }
            MatchMode.ANY -> routine.conditions.any {
                it.type == snapshot.eventType && evaluateCondition(it, snapshot)
            }
        }
    }

    fun evaluateCondition(cond: RoutineCondition, snapshot: DeviceSnapshot): Boolean {
        return when (cond.type) {
            ConditionType.SHAKE_PHONE,
            ConditionType.FLIP_FACE_DOWN,
            ConditionType.TWIST_GESTURE,
            ConditionType.PROXIMITY_NEAR,
            ConditionType.STEP_MOTION,
            ConditionType.PRESSURE_CHANGE -> snapshot.sensorEventActive && snapshot.eventType == cond.type

            ConditionType.LIGHT_BELOW -> snapshot.lightLux <= cond.intParam.coerceAtLeast(1)

            ConditionType.LIGHT_ABOVE -> snapshot.lightLux >= cond.intParam.coerceAtLeast(10)

            ConditionType.MAGNET_DETECTED -> snapshot.magnetMicroTesla >= 95f

            ConditionType.ANDROID_AUTO_CONNECTED -> snapshot.isAndroidAutoConnected

            ConditionType.BLUETOOTH_CONNECTED -> {
                if (snapshot.bluetoothDeviceName.isBlank() && snapshot.bluetoothDeviceAddress.isBlank()) {
                    false
                } else {
                    val filter = cond.textParam.trim()
                    filter.isEmpty() ||
                        snapshot.bluetoothDeviceName.contains(filter, ignoreCase = true) ||
                        snapshot.bluetoothDeviceAddress.equals(filter, ignoreCase = true)
                }
            }

            ConditionType.WIFI_CONNECTED -> {
                if (!snapshot.isWifiConnected) return false
                val filter = cond.textParam.trim()
                filter.isEmpty() || snapshot.wifiSsid.contains(filter, ignoreCase = true)
            }

            ConditionType.HEADPHONES_CONNECTED -> snapshot.isHeadphonesConnected

            ConditionType.TIME_PERIOD -> isInTimePeriod(
                nowMillis = snapshot.nowMillis,
                zoneId = snapshot.zoneId,
                startMinute = cond.startMinute,
                endMinute = cond.endMinute,
                daysOfWeek = cond.daysOfWeek
            )

            ConditionType.CHARGING_CONNECTED -> snapshot.isCharging

            ConditionType.BATTERY_BELOW -> snapshot.batteryPercent <= cond.intParam.coerceIn(1, 100)

            ConditionType.BATTERY_ABOVE -> snapshot.batteryPercent >= cond.intParam.coerceIn(1, 100)

            ConditionType.BATTERY_LOW -> snapshot.isBatteryLowEvent || snapshot.batteryPercent <= 15

            ConditionType.RINGER_MODE -> snapshot.ringerMode == cond.intParam

            ConditionType.SCREEN_STATE -> snapshot.isScreenUnlocked == cond.boolParam

            ConditionType.SMS_KEYWORD -> {
                if (snapshot.smsBody.isBlank()) return false
                if (!CryptoVault.isSenderAllowed(snapshot.smsSender, cond.trustedSenders)) return false
                CryptoVault.smsContainsSecret(
                    smsBody = snapshot.smsBody,
                    storedSaltBase64 = cond.secretSalt,
                    storedHashBase64 = cond.secretHash
                )
            }

            ConditionType.MANUAL -> snapshot.eventType == ConditionType.MANUAL
        }
    }

    /**
     * Checks whether [nowMillis] falls inside [startMinute]..[endMinute] on [daysOfWeek].
     * Properly handles overnight ranges spanning midnight (e.g., 19:00 -> 07:00).
     */
    fun isInTimePeriod(
        nowMillis: Long,
        zoneId: ZoneId,
        startMinute: Int,
        endMinute: Int,
        daysOfWeek: Set<Int>
    ): Boolean {
        if (daysOfWeek.isEmpty()) return false
        val zdt = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val minute = zdt.hour * 60 + zdt.minute
        val today = zdt.dayOfWeek.value
        val yesterday = zdt.minusDays(1).dayOfWeek.value

        return when {
            startMinute == endMinute -> today in daysOfWeek
            startMinute < endMinute -> today in daysOfWeek && minute in startMinute until endMinute
            else -> (today in daysOfWeek && minute >= startMinute) ||
                (yesterday in daysOfWeek && minute < endMinute)
        }
    }

    fun formatMinute(minuteOfDay: Int): String {
        val m = minuteOfDay.coerceIn(0, 1439)
        val h24 = m / 60
        val min = m % 60
        val suffix = if (h24 >= 12) "PM" else "AM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format("%d:%02d %s", h12, min, suffix)
    }
}
