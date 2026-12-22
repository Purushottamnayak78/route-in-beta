package com.pulseroutines.app

import com.pulseroutines.app.domain.model.ActionType
import com.pulseroutines.app.domain.model.ConditionType
import com.pulseroutines.app.domain.model.MatchMode
import com.pulseroutines.app.domain.model.Routine
import com.pulseroutines.app.domain.model.RoutineAction
import com.pulseroutines.app.domain.model.RoutineCondition
import com.pulseroutines.app.engine.DeviceSnapshot
import com.pulseroutines.app.engine.TriggerMatcher
import com.pulseroutines.app.security.CryptoVault
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class TriggerMatcherTest {

    private val utc = ZoneId.of("UTC")

    private fun ms(hour: Int, minute: Int, day: Int = 22): Long =
        LocalDateTime.of(2026, 12, day, hour, minute).atZone(utc).toInstant().toEpochMilli()

    @Test
    fun multiIfAll_requiresEveryConditionToBeTrue() {
        val routine = Routine(
            name = "Evening Car Welcome",
            conditionMatchMode = MatchMode.ALL,
            isEnabled = true,
            conditions = listOf(
                RoutineCondition(ConditionType.ANDROID_AUTO_CONNECTED),
                RoutineCondition(ConditionType.TIME_PERIOD, startMinute = 18 * 60, endMinute = 23 * 60),
                RoutineCondition(ConditionType.BATTERY_ABOVE, intParam = 30)
            ),
            actions = listOf(RoutineAction(ActionType.PLAY_AUDIO_STANDALONE))
        )

        val allPass = DeviceSnapshot(
            eventType = ConditionType.ANDROID_AUTO_CONNECTED,
            nowMillis = ms(19, 30),
            zoneId = utc,
            isAndroidAutoConnected = true,
            batteryPercent = 65
        )
        assertTrue(TriggerMatcher.shouldTrigger(routine, allPass))

        val lowBattery = allPass.copy(batteryPercent = 15)
        assertFalse(TriggerMatcher.shouldTrigger(routine, lowBattery))

        val morningTime = allPass.copy(nowMillis = ms(9, 0))
        assertFalse(TriggerMatcher.shouldTrigger(routine, morningTime))
    }

    @Test
    fun multiIfAny_firesWhenAnyMatchingConditionPasses() {
        val routine = Routine(
            name = "Car Audio",
            conditionMatchMode = MatchMode.ANY,
            isEnabled = true,
            conditions = listOf(
                RoutineCondition(ConditionType.ANDROID_AUTO_CONNECTED),
                RoutineCondition(ConditionType.BLUETOOTH_CONNECTED, textParam = "hyundai")
            ),
            actions = listOf(RoutineAction(ActionType.PLAY_AUDIO_STANDALONE))
        )

        val btSnap = DeviceSnapshot(
            eventType = ConditionType.BLUETOOTH_CONNECTED,
            bluetoothDeviceName = "Hyundai Creta Audio"
        )
        assertTrue(TriggerMatcher.shouldTrigger(routine, btSnap))

        val wrongBt = btSnap.copy(bluetoothDeviceName = "Earbuds")
        assertFalse(TriggerMatcher.shouldTrigger(routine, wrongBt))
    }

    @Test
    fun overnightTimePeriod_handlesMidnightProperly() {
        assertTrue(TriggerMatcher.isInTimePeriod(ms(23, 30, 22), utc, 19 * 60, 7 * 60, setOf(1, 2, 3, 4, 5, 6, 7)))
        assertTrue(TriggerMatcher.isInTimePeriod(ms(2, 15, 23), utc, 19 * 60, 7 * 60, setOf(1, 2, 3, 4, 5, 6, 7)))
        assertFalse(TriggerMatcher.isInTimePeriod(ms(7, 0, 23), utc, 19 * 60, 7 * 60, setOf(1, 2, 3, 4, 5, 6, 7)))
    }

    @Test
    fun smsTrigger_requiresAllowedSenderAndHashedSecret_andRespectsRingerCondition() {
        val salt = CryptoVault.generateSaltBase64()
        val hash = CryptoVault.hashSecret("LOCKNOW99", salt)
        val routine = Routine(
            name = "Lost Rescue",
            conditionMatchMode = MatchMode.ALL,
            isEnabled = true,
            conditions = listOf(
                RoutineCondition(
                    type = ConditionType.SMS_KEYWORD,
                    secretSalt = salt,
                    secretHash = hash,
                    trustedSenders = setOf("+919876543210")
                ),
                RoutineCondition(type = ConditionType.RINGER_MODE, intParam = 0)
            ),
            actions = listOf(RoutineAction(ActionType.PLAY_SIREN, durationSeconds = 120))
        )

        val valid = DeviceSnapshot(
            eventType = ConditionType.SMS_KEYWORD,
            smsSender = "9876543210",
            smsBody = "LOCKNOW99",
            ringerMode = 0
        )
        assertTrue(TriggerMatcher.shouldTrigger(routine, valid))
        assertFalse(TriggerMatcher.shouldTrigger(valid.let { routine }, valid.copy(ringerMode = 2)))
        assertFalse(TriggerMatcher.shouldTrigger(routine, valid.copy(smsSender = "9999900000")))
    }

    @Test
    fun cooldownPreventsRapidReTrigger() {
        val routine = Routine(
            name = "Charge Beep",
            isEnabled = true,
            cooldownSeconds = 60,
            lastTriggeredMillis = 10_000L,
            conditions = listOf(RoutineCondition(ConditionType.CHARGING_CONNECTED)),
            actions = listOf(RoutineAction(ActionType.VIBRATE))
        )
        assertFalse(TriggerMatcher.shouldTrigger(routine, DeviceSnapshot(ConditionType.CHARGING_CONNECTED, nowMillis = 25_000L, isCharging = true)))
        assertTrue(TriggerMatcher.shouldTrigger(routine, DeviceSnapshot(ConditionType.CHARGING_CONNECTED, nowMillis = 75_000L, isCharging = true)))
    }
}
