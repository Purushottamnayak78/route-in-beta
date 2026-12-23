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
        duckMusicPlayer: Boolean = true,
        maxDurationSeconds: Int = 0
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

        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        var stopRunnable: Runnable? = null
        var cleanedUp = false
        fun cleanup() {
            if (cleanedUp) return
            cleanedUp = true
            stopRunnable?.let { handler.removeCallbacks(it) }
            stopRunnable = null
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
                setOnPreparedListener {
                    it.start()
                    if (maxDurationSeconds > 0) {
                        val task = Runnable {
                            cleanup()
                            if (continuation.isActive) continuation.resume(true)
                        }
                        stopRunnable = task
                        handler.postDelayed(task, maxDurationSeconds.coerceIn(1, 3600) * 1000L)
                    }
                }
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
