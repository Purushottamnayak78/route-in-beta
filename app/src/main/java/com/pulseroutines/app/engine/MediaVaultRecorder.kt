package com.pulseroutines.app.engine

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import androidx.core.content.ContextCompat
import com.pulseroutines.app.domain.model.VaultRecording
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Records private audio (.m4a) and stores captured audio/video clips exclusively inside
 * the app's private internal directory (filesDir/recordings) excluded from cloud backups.
 */
object MediaVaultRecorder {

    fun recordingsDir(context: Context): File =
        File(context.filesDir, "recordings").apply { mkdirs() }

    fun newVideoFile(context: Context): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return File(recordingsDir(context), "VID_$stamp.mp4")
    }

    fun listRecordings(context: Context): List<VaultRecording> {
        val files = recordingsDir(context).listFiles() ?: return emptyList()
        return files
            .filter { it.isFile && (it.extension == "m4a" || it.extension == "mp4") }
            .sortedByDescending { it.lastModified() }
            .map { file ->
                VaultRecording(
                    fileName = file.name,
                    absolutePath = file.absolutePath,
                    isVideo = file.extension.equals("mp4", ignoreCase = true),
                    sizeBytes = file.length(),
                    createdAtMillis = file.lastModified()
                )
            }
    }

    fun deleteRecording(path: String): Boolean =
        runCatching { File(path).delete() }.getOrDefault(false)

    suspend fun recordAudioClip(context: Context, durationSeconds: Int = 30): String {
        val hasMic = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) return "RECORD_AUDIO permission not granted"

        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outFile = File(recordingsDir(context), "AUD_$stamp.m4a")
        val safeDuration = durationSeconds.coerceIn(5, 180)

        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        return try {
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            delay(safeDuration * 1000L)
            runCatching { recorder.stop() }
            "Saved private audio clip: ${outFile.name}"
        } catch (e: Exception) {
            outFile.delete()
            "Audio recording failed: ${e.message ?: "error"}"
        } finally {
            runCatching { recorder.release() }
        }
    }
}
