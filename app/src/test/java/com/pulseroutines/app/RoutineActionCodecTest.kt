package com.pulseroutines.app

import com.pulseroutines.app.domain.model.ActionType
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
    fun encodeDecodeConditions_roundTripsMultiIfParameters() {
        val original = listOf(
            RoutineCondition(
                type = ConditionType.TIME_PERIOD,
                startMinute = 19 * 60,
                endMinute = 7 * 60,
                daysOfWeek = setOf(1, 2, 3, 4, 5),
                label = "Weeknights"
            ),
            RoutineCondition(
                type = ConditionType.BLUETOOTH_CONNECTED,
                textParam = "Hyundai;Creta|BT",
                label = "Car BT"
            ),
            RoutineCondition(
                type = ConditionType.SMS_KEYWORD,
                secretSalt = "SALT123==",
                secretHash = "HASH456==",
                trustedSenders = setOf("+919876543210", "+919811122233"),
                label = "Secret SMS"
            )
        )
        assertEquals(original, RoutineActionCodec.decodeConditions(RoutineActionCodec.encodeConditions(original)))
    }
}
