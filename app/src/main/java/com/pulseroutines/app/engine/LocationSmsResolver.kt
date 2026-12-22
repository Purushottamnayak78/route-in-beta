package com.pulseroutines.app.engine

import com.pulseroutines.app.security.CryptoVault

/**
 * Resolves and deduplicates recipient phone numbers for the SEND_LIVE_LOCATION action.
 * Zero Android dependencies so it is directly unit-testable with JUnit 4.
 */
object LocationSmsResolver {

    const val MODE_PREDEFINED = 0
    const val MODE_SENDER_REPLY = 1
    const val MODE_BOTH = 2

    fun parsePhoneList(raw: String): List<String> =
        raw.split(',', ';', '\n')
            .map { it.trim() }
            .filter { it.any(Char::isDigit) }

    fun resolveRecipients(
        mode: Int,
        predefinedRaw: String,
        triggeringSmsSender: String,
        fallbackLostModePhone: String
    ): List<String> {
        val predefined = parsePhoneList(predefinedRaw)
        val sender = triggeringSmsSender.trim().takeIf { it.any(Char::isDigit) }
        val fallback = fallbackLostModePhone.trim().takeIf { it.any(Char::isDigit) }

        val candidates = when (mode) {
            MODE_PREDEFINED -> predefined.ifEmpty { listOfNotNull(fallback) }
            MODE_SENDER_REPLY -> listOfNotNull(sender ?: predefined.firstOrNull() ?: fallback)
            MODE_BOTH -> buildList {
                addAll(predefined)
                if (sender != null) add(sender)
                if (isEmpty() && fallback != null) add(fallback)
            }
            else -> predefined.ifEmpty { listOfNotNull(sender, fallback) }
        }

        // Deduplicate by normalized phone digits (last 10 digits when available)
        val seenKeys = mutableSetOf<String>()
        return candidates.filter { number ->
            val digits = CryptoVault.normalizePhoneDigits(number)
            if (digits.isEmpty()) return@filter false
            val key = if (digits.length >= 10) digits.takeLast(10) else digits
            seenKeys.add(key)
        }
    }

    fun summarizeLabel(mode: Int, predefinedRaw: String): String {
        val predefined = parsePhoneList(predefinedRaw)
        return when (mode) {
            MODE_PREDEFINED -> when (predefined.size) {
                0 -> "Pick recipient number"
                1 -> "GPS SMS → ${predefined.first()}"
                else -> "GPS SMS → ${predefined.size} saved numbers"
            }
            MODE_SENDER_REPLY -> "GPS SMS → SMS sender"
            MODE_BOTH -> when (predefined.size) {
                0 -> "GPS SMS → SMS sender"
                1 -> "GPS SMS → sender + ${predefined.first()}"
                else -> "GPS SMS → sender + ${predefined.size} saved"
            }
            else -> "Send live location SMS"
        }
    }
}
