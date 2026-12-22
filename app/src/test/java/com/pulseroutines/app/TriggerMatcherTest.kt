package com.pulseroutines.app

import com.pulseroutines.app.domain.model.ActionType
import com.pulseroutines.app.domain.model.Routine
import com.pulseroutines.app.domain.model.RoutineAction
import com.pulseroutines.app.domain.model.TriggerType
import com.pulseroutines.app.engine.TriggerMatcher
import com.pulseroutines.app.security.CryptoVault
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TriggerMatcherTest {

    @Test
    fun androidAutoTrigger_respectsEnabledAndCooldown() {
        val routine = Routine(
            name = "Car Welcome",
            description = "Wait 2s then audio",
            triggerType = TriggerType.ANDROID_AUTO_CONNECTED,
            isEnabled = true,
            cooldownSeconds = 60,
            lastTriggeredMillis = 10_000L,
            actions = listOf(RoutineAction(ActionType.DELAY, durationSeconds = 2))
        )

        assertFalse(TriggerMatcher.matchesAndroidAuto(routine, 30_000L))
        assertTrue(TriggerMatcher.matchesAndroidAuto(routine, 75_000L))
        assertFalse(TriggerMatcher.matchesAndroidAuto(routine.copy(isEnabled = false), 75_000L))
    }

    @Test
    fun bluetoothTrigger_filtersDeviceNameCaseInsensitively() {
        val routine = Routine(
            name = "Car BT",
            description = "Connect Hyundai",
            triggerType = TriggerType.BLUETOOTH_CONNECTED,
            triggerParam = "hyundai",
            isEnabled = true,
            actions = listOf(RoutineAction(ActionType.PLAY_AUDIO_STANDALONE))
        )

        assertTrue(TriggerMatcher.matchesBluetooth(routine, "Hyundai Creta Audio", "AA:BB:CC", 100_000L))
        assertFalse(TriggerMatcher.matchesBluetooth(routine, "Living Room Speaker", "DD:EE:FF", 100_000L))
    }

    @Test
    fun smsTrigger_requiresAllowedSenderAndHashedSecret() {
        val salt = CryptoVault.generateSaltBase64()
        val hash = CryptoVault.hashSecret("LOCKNOW99", salt)
        val routine = Routine(
            name = "Lost Rescue",
            description = "Emergency",
            triggerType = TriggerType.SMS_KEYWORD,
            triggerSecretSalt = salt,
            triggerSecretHash = hash,
            trustedSenders = setOf("+919876543210"),
            cooldownSeconds = 30,
            isEnabled = true,
            actions = listOf(RoutineAction(ActionType.LOCK_SCREEN))
        )

        assertTrue(TriggerMatcher.matchesSms(routine, "9876543210", "LOCKNOW99", 50_000L))
        assertFalse(TriggerMatcher.matchesSms(routine, "9999900000", "LOCKNOW99", 50_000L))
        assertFalse(TriggerMatcher.matchesSms(routine, "9876543210", "hello", 50_000L))
    }
}
