package com.pulseroutines.app.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * Pure Kotlin cryptographic helpers for SMS trigger passphrase verification
 * (salted SHA-256 + constant-time equality) and phone number normalization.
 */
object CryptoVault {

    private val random = SecureRandom()

    fun generateSaltBase64(lengthBytes: Int = 16): String {
        val bytes = ByteArray(lengthBytes)
        random.nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun hashSecret(secret: String, saltBase64: String): String {
        val normalized = secret.trim()
        if (normalized.isEmpty()) return ""
        val saltBytes = Base64.getDecoder().decode(saltBase64)
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(saltBytes)
        digest.update(normalized.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(digest.digest())
    }

    fun verifySecretConstantTime(
        candidate: String,
        storedSaltBase64: String,
        storedHashBase64: String
    ): Boolean {
        if (storedSaltBase64.isBlank() || storedHashBase64.isBlank() || candidate.isBlank()) {
            return false
        }
        return try {
            val candidateHash = hashSecret(candidate, storedSaltBase64)
            val a = Base64.getDecoder().decode(candidateHash)
            val b = Base64.getDecoder().decode(storedHashBase64)
            MessageDigest.isEqual(a, b)
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Checks if an incoming SMS body contains the secret passphrase token
     * (either exact body match or standalone whitespace-delimited phrase) using
     * constant-time salted hash comparison against each candidate window.
     */
    fun smsContainsSecret(
        smsBody: String,
        storedSaltBase64: String,
        storedHashBase64: String
    ): Boolean {
        val trimmed = smsBody.trim()
        if (trimmed.isEmpty()) return false
        if (verifySecretConstantTime(trimmed, storedSaltBase64, storedHashBase64)) {
            return true
        }
        val cleanWhole = trimmed.trim { !it.isLetterOrDigit() }
        if (cleanWhole.isNotEmpty() && verifySecretConstantTime(cleanWhole, storedSaltBase64, storedHashBase64)) {
            return true
        }
        val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        val cleanTokens = tokens.map { it.trim { ch -> !ch.isLetterOrDigit() } }.filter { it.isNotBlank() }
        for (source in listOf(tokens, cleanTokens)) {
            for (len in 1..3) {
                for (i in 0..(source.size - len)) {
                    val phrase = source.subList(i, i + len).joinToString(" ")
                    if (verifySecretConstantTime(phrase, storedSaltBase64, storedHashBase64)) {
                        return true
                    }
                }
            }
        }
        return false
    }

    /**
     * Parses a comma- or newline-separated keyword list into trimmed non-empty tokens.
     */
    fun parseKeywords(raw: String): List<String> =
        raw.split(',', '\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    /**
     * Matches when ANY keyword in a comma/newline-separated list is present in text.
     * Blank keyword list matches everything (used for "any notification / any message").
     */
    fun textMatchesAnyKeyword(
        text: String,
        keywordsRaw: String,
        caseSensitive: Boolean = false
    ): Boolean {
        val keywords = parseKeywords(keywordsRaw)
        if (keywords.isEmpty()) return true
        if (text.isBlank()) return false
        return keywords.any { kw -> text.contains(kw, ignoreCase = !caseSensitive) }
    }

    /**
     * Evaluates an SMS trigger supporting:
     * 1. Multi-keyword plain list (`plainKeywordsRaw`, comma-separated) with configurable `caseSensitive`.
     * 2. Legacy single hashed secret passphrase (`storedSaltBase64` + `storedHashBase64`).
     */
    fun smsMatchesTrigger(
        smsBody: String,
        storedSaltBase64: String,
        storedHashBase64: String,
        plainKeywordsRaw: String,
        caseSensitive: Boolean
    ): Boolean {
        if (smsBody.isBlank()) return false
        val keywords = parseKeywords(plainKeywordsRaw)
        if (keywords.isNotEmpty()) {
            return keywords.any { kw -> smsBody.contains(kw, ignoreCase = !caseSensitive) }
        }
        return smsContainsSecret(smsBody, storedSaltBase64, storedHashBase64)
    }

    fun normalizePhoneDigits(raw: String): String =
        raw.filter { it.isDigit() }

    fun isSenderAllowed(sender: String, allowlist: Set<String>): Boolean {
        if (allowlist.isEmpty()) return true
        val normalizedSender = normalizePhoneDigits(sender)
        if (normalizedSender.isEmpty()) return false
        return allowlist.any { allowed ->
            val normAllowed = normalizePhoneDigits(allowed)
            normAllowed.isNotEmpty() && (
                normalizedSender == normAllowed ||
                    (normalizedSender.length >= 10 && normAllowed.length >= 10 &&
                        normalizedSender.takeLast(10) == normAllowed.takeLast(10))
                )
        }
    }
}
