package com.pulseroutines.app.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Plays a user-selected audio file completely standalone using transient ducking focus
 * (AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK). It NEVER launches Spotify/YouTube Music and
 * NEVER registers a MediaSession, so the user's music player resumes right after!
 */
object StandaloneAudioPlayer {

    @Volatile
    private var activePlayer: MediaPlayer? = null

    suspend fun playAndWait(
        context: Context,
        uriString: String,
        duckMusicPlayer: Boolean = true
    ): Boolean = suspendCancellableCoroutine { continuation ->
        stop()

        val uri = runCatching { Uri.parse(uriString) }.getOrNull()
        if (uri == null || uriString.isBlank()) {
            continuation.resume(false)
            return@suspendCancellableCoroutine
        }

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        val focusGain = if (duckMusicPlayer) {
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
        } else {
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
        }

        val focusRequest = AudioFocusRequest.Builder(focusGain)
            .setAudioAttributes(attrs)
            .setWillPauseWhenDucked(false)
            .build()

        audioManager.requestAudioFocus(focusRequest)

        var cleanedUp = false
        fun cleanup() {
            if (cleanedUp) return
            cleanedUp = true
            runCatching {
                activePlayer?.stop()
                activePlayer?.release()
            }
            activePlayer = null
            runCatching { audioManager.abandonAudioFocusRequest(focusRequest) }
        }

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(attrs)
                setDataSource(context, uri)
                setOnPreparedListener { it.start() }
                setOnCompletionListener {
                    cleanup()
                    if (continuation.isActive) continuation.resume(true)
                }
                setOnErrorListener { _, _, _ ->
                    cleanup()
                    if (continuation.isActive) continuation.resume(false)
                    true
                }
            }
            activePlayer = player
            player.prepareAsync()
        } catch (_: Exception) {
            cleanup()
            if (continuation.isActive) continuation.resume(false)
        }

        continuation.invokeOnCancellation {
            cleanup()
        }
    }

    fun stop() {
        runCatching {
            activePlayer?.stop()
            activePlayer?.release()
        }
        activePlayer = null
    }
}
