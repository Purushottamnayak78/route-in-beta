package com.pulseroutines.app.engine

import com.pulseroutines.app.domain.model.Routine
import com.pulseroutines.app.domain.model.TriggerType
import com.pulseroutines.app.security.CryptoVault

/**
 * Pure Kotlin trigger matcher enforcing cooldown rate-limits, Bluetooth car name matching,
 * trusted sender allowlists, and constant-time hashed SMS passphrase matching.
 */
object TriggerMatcher {

    fun isCooldownElapsed(routine: Routine, nowMillis: Long): Boolean {
        val cooldownMs = routine.cooldownSeconds.coerceAtLeast(0) * 1000L
        return routine.lastTriggeredMillis <= 0L || (nowMillis - routine.lastTriggeredMillis) >= cooldownMs
    }

    fun matchesAndroidAuto(routine: Routine, nowMillis: Long): Boolean =
        routine.isEnabled &&
            routine.triggerType == TriggerType.ANDROID_AUTO_CONNECTED &&
            isCooldownElapsed(routine, nowMillis)

    fun matchesBluetooth(
        routine: Routine,
        deviceName: String,
        deviceAddress: String,
        nowMillis: Long
    ): Boolean {
        if (!routine.isEnabled || routine.triggerType != TriggerType.BLUETOOTH_CONNECTED) return false
        if (!isCooldownElapsed(routine, nowMillis)) return false
        val filter = routine.triggerParam.trim()
        if (filter.isEmpty()) return true
        return deviceName.contains(filter, ignoreCase = true) ||
            deviceAddress.equals(filter, ignoreCase = true)
    }

    fun matchesSms(
        routine: Routine,
        sender: String,
        body: String,
        nowMillis: Long
    ): Boolean {
        if (!routine.isEnabled || routine.triggerType != TriggerType.SMS_KEYWORD) return false
        if (!isCooldownElapsed(routine, nowMillis)) return false
        if (!CryptoVault.isSenderAllowed(sender, routine.trustedSenders)) return false
        return CryptoVault.smsContainsSecret(
            smsBody = body,
            storedSaltBase64 = routine.triggerSecretSalt,
            storedHashBase64 = routine.triggerSecretHash
        )
    }

    fun matchesSimpleTrigger(
        routine: Routine,
        type: TriggerType,
        nowMillis: Long
    ): Boolean = routine.isEnabled &&
        routine.triggerType == type &&
        isCooldownElapsed(routine, nowMillis)
}
