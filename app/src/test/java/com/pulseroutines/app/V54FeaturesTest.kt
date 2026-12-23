package com.pulseroutines.app

import com.pulseroutines.app.domain.model.ActionType
import com.pulseroutines.app.domain.model.ConditionJoiner
import com.pulseroutines.app.domain.model.ConditionType
import com.pulseroutines.app.domain.model.EndBehavior
import com.pulseroutines.app.domain.model.RoutineAction
import com.pulseroutines.app.domain.model.RoutineCondition
import com.pulseroutines.app.engine.RoutineActionCodec
import com.pulseroutines.app.security.CryptoVault
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V54FeaturesTest {

    @Test
    fun multiKeywordNotification_caseInsensitiveAndSensitive() {
        assertTrue(CryptoVault.textMatchesAnyKeyword("Urgent alert from Mom", "sos, urgent, lost", caseSensitive = false))
        assertFalse(CryptoVault.textMatchesAnyKeyword("Urgent alert from Mom", "sos, urgent, lost", caseSensitive = true))
        assertTrue(CryptoVault.textMatchesAnyKeyword("Urgent alert from Mom", "SOS, Urgent, lost", caseSensitive = true))
        assertTrue(CryptoVault.textMatchesAnyKeyword("Anything here", "   ", caseSensitive = false))
        assertFalse(CryptoVault.textMatchesAnyKeyword("Normal hello message", "sos, urgent", caseSensitive = false))
    }

    @Test
    fun smsTrigger_supportsMultiKeywordAndLegacyHash() {
        assertTrue(
            CryptoVault.smsMatchesTrigger(
                smsBody = "hey findme now",
                storedSaltBase64 = "",
                storedHashBase64 = "",
                plainKeywordsRaw = "SOS, FINDME",
                caseSensitive = false
            )
        )
        assertFalse(
            CryptoVault.smsMatchesTrigger(
                smsBody = "hey findme now",
                storedSaltBase64 = "",
                storedHashBase64 = "",
                plainKeywordsRaw = "SOS, FINDME",
                caseSensitive = true
            )
        )
        val salt = CryptoVault.generateSaltBase64()
        val hash = CryptoVault.hashSecret("Alpha9", salt)
        assertTrue(
            CryptoVault.smsMatchesTrigger(
                smsBody = "Ping Alpha9 please",
                storedSaltBase64 = salt,
                storedHashBase64 = hash,
                plainKeywordsRaw = "",
                caseSensitive = true
            )
        )
    }

    @Test
    fun codec_roundTripsCaseSensitiveAndEndBehaviorMetadata() {
        val conds = listOf(
            RoutineCondition(
                type = ConditionType.SMS_KEYWORD,
                textParam = "SOS, FINDME",
                trustedSenders = setOf("+919876543210"),
                joinWithPrev = ConditionJoiner.AND,
                caseSensitive = true
            ),
            RoutineCondition(
                type = ConditionType.NOTIFICATION_RECEIVED,
                textParam = "WhatsApp, alert",
                joinWithPrev = ConditionJoiner.OR,
                caseSensitive = false
            )
        )
        val decodedConds = RoutineActionCodec.decodeConditions(RoutineActionCodec.encodeConditions(conds))
        assertEquals(2, decodedConds.size)
        assertTrue(decodedConds[0].caseSensitive)
        assertFalse(decodedConds[1].caseSensitive)
        assertEquals("SOS, FINDME", decodedConds[0].textParam)
        assertEquals(setOf("+919876543210"), decodedConds[0].trustedSenders)

        val actions = listOf(
            RoutineAction(type = ActionType.PLAY_AUDIO_STANDALONE, durationSeconds = 45, uriString = "content://audio/1", label = "Intro"),
            RoutineAction(type = ActionType.PLAY_SIREN, durationSeconds = 180)
        )
        val followUp = RoutineAction(type = ActionType.SHOW_NOTIFICATION, textValue = "Done!", label = "Notify done")
        val encoded = RoutineActionCodec.encode(actions, EndBehavior.RUN_FOLLOWUP, followUp)
        val decoded = RoutineActionCodec.decodeWithMeta(encoded)
        assertEquals(2, decoded.actions.size)
        assertEquals(45, decoded.actions[0].durationSeconds)
        assertEquals(EndBehavior.RUN_FOLLOWUP, decoded.endBehavior)
        assertNotNull(decoded.followUpAction)
        assertEquals("Done!", decoded.followUpAction?.textValue)
    }
}
