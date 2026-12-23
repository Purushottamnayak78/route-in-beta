package com.pulseroutines.app

import com.pulseroutines.app.domain.model.ActionType
import com.pulseroutines.app.domain.model.ConditionJoiner
import com.pulseroutines.app.domain.model.ConditionType
import com.pulseroutines.app.domain.model.RoutineAction
import com.pulseroutines.app.domain.model.RoutineCondition
import com.pulseroutines.app.engine.RoutineActionCodec
import org.junit.Assert.assertEquals
import org.junit.Test

class RoutineActionCodecTest {

    @Test
    fun encodeDecodeActions_roundTripsAllFields() {
        val original = listOf(
            RoutineAction(ActionType.DELAY, durationSeconds = 2, label = "Wait 2s"),
            RoutineAction(
                ActionType.PLAY_AUDIO_STANDALONE,
                durationSeconds = 0,
                intValue = 85,
                uriString = "content://downloads/welcome;car|mix.mp3",
                boolValue = true,
                label = "welcome;car|mix.mp3"
            ),
            RoutineAction(ActionType.SET_BRIGHTNESS, intValue = 25, label = "Brightness 25%"),
            RoutineAction(ActionType.OPEN_APP, textValue = "com.spotify.music", label = "Open Spotify")
        )
        assertEquals(original, RoutineActionCodec.decode(RoutineActionCodec.encode(original)))
    }

    @Test
    fun encodeDecodeConditions_roundTripsMultiIfParametersAndJoiners() {
        val original = listOf(
            RoutineCondition(
                type = ConditionType.TIME_PERIOD,
                startMinute = 19 * 60,
                endMinute = 7 * 60,
                daysOfWeek = setOf(1, 2, 3, 4, 5),
                label = "Weeknights"
            ),
            RoutineCondition(
                type = ConditionType.BLUETOOTH_DEVICE,
                textParam = "Hyundai;Creta|BT",
                label = "Car BT",
                joinWithPrev = ConditionJoiner.OR
            ),
            RoutineCondition(
                type = ConditionType.SMS_KEYWORD,
                secretSalt = "SALT123==",
                secretHash = "HASH456==",
                trustedSenders = setOf("+919876543210", "+919811122233"),
                label = "Secret SMS",
                joinWithPrev = ConditionJoiner.AND
            )
        )
        assertEquals(original, RoutineActionCodec.decodeConditions(RoutineActionCodec.encodeConditions(original)))
    }

    @Test
    fun decodeConditions_migratesLegacyV3ConditionNames() {
        val current = listOf(
            RoutineCondition(type = ConditionType.BLUETOOTH_DEVICE, textParam = "Car", label = "Car"),
            RoutineCondition(type = ConditionType.WIFI_NETWORK, textParam = "Home", label = "Home")
        )
        val legacyEncoded = RoutineActionCodec.encodeConditions(current)
            .split(";")
            .joinToString(";") { row ->
                row.split("|")
                    .take(11)
                    .mapIndexed { idx, field ->
                        when {
                            idx == 0 && field == "BLUETOOTH_DEVICE" -> "BLUETOOTH_CONNECTED"
                            idx == 0 && field == "WIFI_NETWORK" -> "WIFI_CONNECTED"
                            else -> field
                        }
                    }
                    .joinToString("|")
            }
        val decoded = RoutineActionCodec.decodeConditions(legacyEncoded)
        assertEquals(2, decoded.size)
        assertEquals(ConditionType.BLUETOOTH_DEVICE, decoded[0].type)
        assertEquals(ConditionType.WIFI_NETWORK, decoded[1].type)
    }

    @Test
    fun decodeActions_migratesLegacyWifiDataAndRoundTripsCameraControls() {
        val modern = listOf(
            RoutineAction(ActionType.TOGGLE_WIFI, boolValue = false, label = "Wi-Fi OFF"),
            RoutineAction(ActionType.TOGGLE_MOBILE_DATA, boolValue = true, label = "Mobile Data ON"),
            RoutineAction(ActionType.TOGGLE_LOCATION, boolValue = true, label = "Location ON"),
            RoutineAction(ActionType.RECORD_VIDEO, durationSeconds = 45, intValue = 1, label = "Video 45s (Front Cam)"),
            RoutineAction(ActionType.TAKE_PHOTO, intValue = 1, label = "Photo (Front Camera)"),
            RoutineAction(ActionType.RECORD_AUDIO, durationSeconds = 120, label = "Record audio (120s)")
        )
        assertEquals(modern, RoutineActionCodec.decode(RoutineActionCodec.encode(modern)))

        val legacyActionEncoded = RoutineActionCodec.encode(listOf(modern.first()))
            .replaceFirst("TOGGLE_WIFI", "TOGGLE_WIFI_DATA")
        val migrated = RoutineActionCodec.decode(legacyActionEncoded)
        assertEquals(1, migrated.size)
        assertEquals(ActionType.TOGGLE_WIFI, migrated[0].type)
    }
}
