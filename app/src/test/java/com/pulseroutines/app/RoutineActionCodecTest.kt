package com.pulseroutines.app

import com.pulseroutines.app.domain.model.ActionType
import com.pulseroutines.app.domain.model.RoutineAction
import com.pulseroutines.app.engine.RoutineActionCodec
import org.junit.Assert.assertEquals
import org.junit.Test

class RoutineActionCodecTest {

    @Test
    fun encodeDecode_roundTripsSpecialCharactersUrisAndDurations() {
        val original = listOf(
            RoutineAction(ActionType.DELAY, durationSeconds = 2, label = "Wait 2 sec"),
            RoutineAction(
                ActionType.PLAY_AUDIO_STANDALONE,
                durationSeconds = 0,
                uriString = "content://com.android.providers.downloads.documents/document/raw%3A%2Fstorage%2Fwelcome;car|mix.mp3",
                boolValue = true,
                label = "welcome;car|mix.mp3"
            ),
            RoutineAction(ActionType.PLAY_SIREN, durationSeconds = 120, label = "2-min siren"),
            RoutineAction(ActionType.SPEAK_TEXT, textValue = "Welcome! Safe drive; buckle up.", label = "TTS")
        )

        val encoded = RoutineActionCodec.encode(original)
        val decoded = RoutineActionCodec.decode(encoded)

        assertEquals(original, decoded)
    }
}
