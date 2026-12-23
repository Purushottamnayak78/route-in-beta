package com.pulseroutines.app

import com.pulseroutines.app.security.CryptoVault
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CryptoVaultTest {

    @Test
    fun saltedHash_producesDifferentHashesForDifferentSalts_andVerifiesCorrectly() {
        val saltA = CryptoVault.generateSaltBase64()
        val saltB = CryptoVault.generateSaltBase64()
        val hashA = CryptoVault.hashSecret("FINDME99", saltA)
        val hashB = CryptoVault.hashSecret("FINDME99", saltB)

        assertNotEquals(hashA, hashB)
        assertTrue(CryptoVault.verifySecretConstantTime("FINDME99", saltA, hashA))
        assertTrue(CryptoVault.verifySecretConstantTime("  FINDME99  ", saltA, hashA))
        assertFalse(CryptoVault.verifySecretConstantTime("findme99", saltA, hashA))
        assertFalse(CryptoVault.verifySecretConstantTime("WRONG", saltA, hashA))
    }

    @Test
    fun smsContainsSecret_matchesExactOrPhraseWindow() {
        val salt = CryptoVault.generateSaltBase64()
        val hash = CryptoVault.hashSecret("RESCUE42", salt)

        assertTrue(CryptoVault.smsContainsSecret("RESCUE42", salt, hash))
        assertTrue(CryptoVault.smsContainsSecret("Hey urgent RESCUE42 please", salt, hash))
        assertTrue(CryptoVault.smsContainsSecret("URGENT! RESCUE42.", salt, hash))
        assertTrue(CryptoVault.smsContainsSecret("\"RESCUE42\"!", salt, hash))
        assertFalse(CryptoVault.smsContainsSecret("Just checking in today", salt, hash))
    }

    @Test
    fun senderAllowlist_normalizesCountryCodes() {
        val allow = setOf("+91 98765-43210")
        assertTrue(CryptoVault.isSenderAllowed("9876543210", allow))
        assertTrue(CryptoVault.isSenderAllowed("09876543210", allow))
        assertTrue(CryptoVault.isSenderAllowed("+919876543210", allow))
        assertFalse(CryptoVault.isSenderAllowed("+919999900000", allow))
        assertTrue(CryptoVault.isSenderAllowed("+919999900000", emptySet()))
    }
}
