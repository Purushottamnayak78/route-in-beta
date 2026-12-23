package com.pulseroutines.app.engine

import com.pulseroutines.app.domain.model.ConditionJoiner
import com.pulseroutines.app.domain.model.ConditionType
import com.pulseroutines.app.domain.model.MatchMode
import com.pulseroutines.app.domain.model.Routine
import com.pulseroutines.app.domain.model.RoutineCondition
import com.pulseroutines.app.security.CryptoVault
import java.time.Instant
import java.time.ZoneId

data class DeviceSnapshot(
    val eventType: ConditionType,
    val nowMillis: Long = System.currentTimeMillis(),
    val zoneId: ZoneId = ZoneId.systemDefault(),
    val isAndroidAutoConnected: Boolean = false,
    val bluetoothDeviceName: String = "",
    val bluetoothDeviceAddress: String = "",
    val isWifiConnected: Boolean = false,
    val isWifiOn: Boolean = false,
    val wifiSsid: String = "",
    val wifiStrengthLevel: Int = 3,
    val isAirplaneModeOn: Boolean = false,
    val isMobileDataOn: Boolean = false,
    val isHeadphonesConnected: Boolean = false,
    val isCharging: Boolean = false,
    val batteryPercent: Int = 100,
    val isBatteryLowEvent: Boolean = false,
    val isPowerSavingOn: Boolean = false,
    val isDarkModeOn: Boolean = false,
    /** 0 = silent, 1 = vibrate, 2 = normal */
    val ringerMode: Int = 2,
    val isScreenUnlocked: Boolean = true,
    val smsSender: String = "",
    val smsBody: String = "",
    val lightLux: Float = 100f,
    val magnetMicroTesla: Float = 45f,
    val sensorEventActive: Boolean = false,
    val activeModeNames: Set<String> = emptySet(),
    val openedAppPackage: String = "",
    val callState: String = "",
    val notificationText: String = "",
    val isMediaPlaying: Boolean = false
)

object TriggerMatcher {

    fun isCooldownElapsed(routine: Routine, nowMillis: Long): Boolean {
        val cooldownMs = routine.cooldownSeconds.coerceAtLeast(0) * 1000L
        return routine.lastTriggeredMillis <= 0L || (nowMillis - routine.lastTriggeredMillis) >= cooldownMs
    }

    /**
     * Evaluates boolean condition chains supporting:
     * - Per-condition AND/OR joiners (e.g., A AND B OR C => (A && B) || C, standard precedence!)
     * - Legacy ALL / ANY MatchMode when all joiners match uniformly.
     */
    fun shouldTrigger(routine: Routine, snapshot: DeviceSnapshot): Boolean {
        if (!routine.isEnabled || routine.conditions.isEmpty() || routine.actions.isEmpty()) {
            return false
        }
        if (!isCooldownElapsed(routine, snapshot.nowMillis)) return false

        val hasEventCondition = routine.conditions.any { it.type == snapshot.eventType }
        if (!hasEventCondition) return false

        val hasMixedJoiners = routine.conditions.drop(1).any { it.joinWithPrev == ConditionJoiner.OR }
        if (hasMixedJoiners) {
            return evaluateBooleanChain(routine.conditions, snapshot)
        }

        return when (routine.conditionMatchMode) {
            MatchMode.ALL -> routine.conditions.all { evaluateCondition(it, snapshot) }
            MatchMode.ANY -> routine.conditions.any {
                it.type == snapshot.eventType && evaluateCondition(it, snapshot)
            }
        }
    }

    /**
     * Standard boolean precedence: split into OR groups, where each group is AND-joined.
     * Example: [A, AND B, OR C, AND D] => (A && B) || (C && D).
     */
    fun evaluateBooleanChain(
        conditions: List<RoutineCondition>,
        snapshot: DeviceSnapshot
    ): Boolean {
        if (conditions.isEmpty()) return false
        val orGroups = mutableListOf<MutableList<RoutineCondition>>()
        conditions.forEachIndexed { index, cond ->
            if (index == 0 || cond.joinWithPrev == ConditionJoiner.OR) {
                orGroups.add(mutableListOf(cond))
            } else {
                orGroups.last().add(cond)
            }
        }
        return orGroups.any { group -> group.all { evaluateCondition(it, snapshot) } }
    }

    fun formatBooleanFormula(
        conditions: List<RoutineCondition>,
        fallbackMode: MatchMode = MatchMode.ALL
    ): String {
        if (conditions.isEmpty()) return "No conditions"
        if (conditions.size == 1) return conditions.first().label.ifBlank { conditions.first().type.displayName }
        val hasOr = conditions.drop(1).any { it.joinWithPrev == ConditionJoiner.OR }
        return buildString {
            conditions.forEachIndexed { idx, cond ->
                if (idx > 0) {
                    val op = if (hasOr) cond.joinWithPrev.label else {
                        if (fallbackMode == MatchMode.ANY) "OR" else "AND"
                    }
                    append(" $op ")
                }
                append(cond.label.ifBlank { cond.type.displayName })
            }
        }
    }

    fun evaluateCondition(cond: RoutineCondition, snapshot: DeviceSnapshot): Boolean {
        return when (cond.type) {
            ConditionType.MODE_ACTIVE ->
                cond.textParam.isBlank() || snapshot.activeModeNames.any { it.equals(cond.textParam, ignoreCase = true) }

            ConditionType.MANUAL -> snapshot.eventType == ConditionType.MANUAL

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

            ConditionType.BLUETOOTH_DEVICE -> {
                if (snapshot.bluetoothDeviceName.isBlank() && snapshot.bluetoothDeviceAddress.isBlank()) {
                    false
                } else {
                    val filter = cond.textParam.trim()
                    filter.isEmpty() ||
                        snapshot.bluetoothDeviceName.contains(filter, ignoreCase = true) ||
                        snapshot.bluetoothDeviceAddress.equals(filter, ignoreCase = true)
                }
            }

            ConditionType.WIFI_NETWORK -> {
                if (!snapshot.isWifiConnected) return false
                val filter = cond.textParam.trim()
                filter.isEmpty() || snapshot.wifiSsid.contains(filter, ignoreCase = true)
            }

            ConditionType.WIFI_STRENGTH -> snapshot.isWifiConnected && snapshot.wifiStrengthLevel >= cond.intParam.coerceIn(1, 4)
            ConditionType.WIFI_STATE -> snapshot.isWifiOn == cond.boolParam
            ConditionType.FLIGHT_MODE -> snapshot.isAirplaneModeOn == cond.boolParam
            ConditionType.MOBILE_DATA -> snapshot.isMobileDataOn == cond.boolParam
            ConditionType.MOBILE_HOTSPOT -> snapshot.eventType == ConditionType.MOBILE_HOTSPOT
            ConditionType.NFC_TAGGED -> snapshot.eventType == ConditionType.NFC_TAGGED

            ConditionType.SAMSUNG_DEX,
            ConditionType.SMART_VIEW,
            ConditionType.LINK_TO_WINDOWS,
            ConditionType.MULTI_CONTROL,
            ConditionType.GAME_PLAYED,
            ConditionType.ALARM_RINGING,
            ConditionType.ALARM_DISMISSED,
            ConditionType.S_PEN_ACTION,
            ConditionType.BUTTON_ACTION -> snapshot.eventType == cond.type

            ConditionType.HEADPHONES_CONNECTED -> snapshot.isHeadphonesConnected
            ConditionType.CHARGING_CONNECTED -> snapshot.isCharging
            ConditionType.BATTERY_BELOW -> snapshot.batteryPercent <= cond.intParam.coerceIn(1, 100)
            ConditionType.BATTERY_ABOVE -> snapshot.batteryPercent >= cond.intParam.coerceIn(1, 100)
            ConditionType.BATTERY_LOW -> snapshot.isBatteryLowEvent || snapshot.batteryPercent <= 15
            ConditionType.POWER_SAVING -> snapshot.isPowerSavingOn == cond.boolParam
            ConditionType.DARK_MODE -> snapshot.isDarkModeOn == cond.boolParam
            ConditionType.RINGER_MODE -> snapshot.ringerMode == cond.intParam
            ConditionType.SCREEN_STATE -> snapshot.isScreenUnlocked == cond.boolParam

            ConditionType.SPECIFIC_TIME -> {
                val zdt = Instant.ofEpochMilli(snapshot.nowMillis).atZone(snapshot.zoneId)
                val nowMin = zdt.hour * 60 + zdt.minute
                zdt.dayOfWeek.value in cond.daysOfWeek && nowMin == cond.startMinute
            }

            ConditionType.TIME_PERIOD -> isInTimePeriod(
                nowMillis = snapshot.nowMillis,
                zoneId = snapshot.zoneId,
                startMinute = cond.startMinute,
                endMinute = cond.endMinute,
                daysOfWeek = cond.daysOfWeek
            )

            ConditionType.PLACE -> snapshot.eventType == ConditionType.PLACE

            ConditionType.APP_OPENED ->
                cond.textParam.isBlank() || snapshot.openedAppPackage.equals(cond.textParam, ignoreCase = true)

            ConditionType.NOTIFICATION_RECEIVED ->
                CryptoVault.textMatchesAnyKeyword(
                    text = snapshot.notificationText,
                    keywordsRaw = cond.textParam,
                    caseSensitive = cond.caseSensitive
                )

            ConditionType.MEDIA_PLAYING -> snapshot.isMediaPlaying == cond.boolParam

            ConditionType.INCOMING_CALL -> snapshot.callState == "RINGING"
            ConditionType.DURING_CALL -> snapshot.callState == "OFFHOOK"
            ConditionType.CALL_ENDED -> snapshot.callState == "IDLE"

            ConditionType.SMS_KEYWORD -> {
                if (snapshot.smsBody.isBlank()) return false
                if (!CryptoVault.isSenderAllowed(snapshot.smsSender, cond.trustedSenders)) return false
                CryptoVault.smsMatchesTrigger(
                    smsBody = snapshot.smsBody,
                    storedSaltBase64 = cond.secretSalt,
                    storedHashBase64 = cond.secretHash,
                    plainKeywordsRaw = cond.textParam,
                    caseSensitive = cond.caseSensitive
                )
            }
        }
    }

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
