package com.pulseroutines.app.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.sin

/**
 * Synthesizes a loud dual-tone emergency siren directly via AudioTrack on STREAM_ALARM.
 * Works even when the device is on Silent/Vibrate and requires zero bundled audio files.
 */
object SirenGenerator {

    private val isPlayingFlag = AtomicBoolean(false)

    val isPlaying: Boolean
        get() = isPlayingFlag.get()

    fun stop() {
        isPlayingFlag.set(false)
    }

    suspend fun playSiren(context: Context, durationSeconds: Int = 120) =
        withContext(Dispatchers.Default) {
            val safeDuration = durationSeconds.coerceIn(5, 300)
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val previousAlarmVol = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
            val maxAlarmVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            runCatching {
                audioManager.setStreamVolume(AudioManager.STREAM_ALARM, maxAlarmVol, 0)
            }

            val sampleRate = 22_050
            val chunkSamples = sampleRate / 10
            val buffer = ShortArray(chunkSamples)
            val minBufBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBufBytes, chunkSamples * 2))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            isPlayingFlag.set(true)
            val endTimeMs = System.currentTimeMillis() + (safeDuration * 1000L)
            var phase = 0.0
            var sampleIndex = 0L

            try {
                track.play()
                while (isActive && isPlayingFlag.get() && System.currentTimeMillis() < endTimeMs) {
                    for (i in 0 until chunkSamples) {
                        val t = sampleIndex.toDouble() / sampleRate.toDouble()
                        // Smooth police/emergency sweep between 820 Hz and 1680 Hz every 1.1s
                        val sweep = 0.5 + 0.5 * sin(2.0 * PI * t / 1.1)
                        val freq = 820.0 + (860.0 * sweep)
                        phase += 2.0 * PI * freq / sampleRate
                        buffer[i] = (sin(phase) * Short.MAX_VALUE * 0.92).toInt().toShort()
                        sampleIndex++
                    }
                    track.write(buffer, 0, buffer.size)
                }
            } catch (_: Exception) {
                // Gracefully release track on interruption
            } finally {
                isPlayingFlag.set(false)
                runCatching {
                    track.stop()
                    track.release()
                }
                runCatching {
                    audioManager.setStreamVolume(AudioManager.STREAM_ALARM, previousAlarmVol, 0)
                }
            }
        }
}
