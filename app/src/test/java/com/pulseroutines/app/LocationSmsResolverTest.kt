package com.pulseroutines.app

import com.pulseroutines.app.engine.LocationSmsResolver
import org.junit.Assert.assertEquals
import org.junit.Test

class LocationSmsResolverTest {

    @Test
    fun predefinedMode_returnsAllParsedNumbers_andFallsBackWhenEmpty() {
        val result = LocationSmsResolver.resolveRecipients(
            mode = LocationSmsResolver.MODE_PREDEFINED,
            predefinedRaw = "+91 98765 43210, +919811122233",
            triggeringSmsSender = "+919999900000",
            fallbackLostModePhone = "+919000011111"
        )
        assertEquals(listOf("+91 98765 43210", "+919811122233"), result)

        val fallback = LocationSmsResolver.resolveRecipients(
            mode = LocationSmsResolver.MODE_PREDEFINED,
            predefinedRaw = "   ",
            triggeringSmsSender = "+919999900000",
            fallbackLostModePhone = "+919000011111"
        )
        assertEquals(listOf("+919000011111"), fallback)
    }

    @Test
    fun senderReplyMode_prefersTriggeringSender_thenPredefined_thenFallback() {
        assertEquals(
            listOf("+919999900000"),
            LocationSmsResolver.resolveRecipients(
                mode = LocationSmsResolver.MODE_SENDER_REPLY,
                predefinedRaw = "+919876543210",
                triggeringSmsSender = "+919999900000",
                fallbackLostModePhone = "+919000011111"
            )
        )
        assertEquals(
            listOf("+919876543210"),
            LocationSmsResolver.resolveRecipients(
                mode = LocationSmsResolver.MODE_SENDER_REPLY,
                predefinedRaw = "+919876543210",
                triggeringSmsSender = "",
                fallbackLostModePhone = "+919000011111"
            )
        )
    }

    @Test
    fun bothMode_deduplicatesMatchingCountryCodeNumbers() {
        val result = LocationSmsResolver.resolveRecipients(
            mode = LocationSmsResolver.MODE_BOTH,
            predefinedRaw = "+91 98765 43210, +919811122233",
            triggeringSmsSender = "9876543210",
            fallbackLostModePhone = ""
        )
        assertEquals(listOf("+91 98765 43210", "+919811122233"), result)
    }

    @Test
    fun summarizeLabel_formatsClearly() {
        assertEquals(
            "GPS SMS → +919876543210",
            LocationSmsResolver.summarizeLabel(LocationSmsResolver.MODE_PREDEFINED, "+919876543210")
        )
        assertEquals(
            "GPS SMS → 2 saved numbers",
            LocationSmsResolver.summarizeLabel(LocationSmsResolver.MODE_PREDEFINED, "+919876543210, +919811122233")
        )
        assertEquals(
            "GPS SMS → SMS sender",
            LocationSmsResolver.summarizeLabel(LocationSmsResolver.MODE_SENDER_REPLY, "")
        )
    }
}
