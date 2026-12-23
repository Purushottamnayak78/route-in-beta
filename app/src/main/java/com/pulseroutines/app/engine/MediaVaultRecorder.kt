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
 * Records private audio (.m4a) and stores captured audio, video (.mp4), and photo (.jpg)
 * files exclusively inside the app's private internal directory (filesDir/recordings).
 */
object MediaVaultRecorder {

    fun recordingsDir(context: Context): File =
        File(context.filesDir, "recordings").apply { mkdirs() }

    fun newVideoFile(context: Context): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return File(recordingsDir(context), "VID_$stamp.mp4")
    }

    fun newPhotoFile(context: Context): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return File(recordingsDir(context), "IMG_$stamp.jpg")
    }

    fun listRecordings(context: Context): List<VaultRecording> {
        val files = recordingsDir(context).listFiles() ?: return emptyList()
        return files
            .filter {
                it.isFile && (
                    it.extension.equals("m4a", ignoreCase = true) ||
                        it.extension.equals("mp4", ignoreCase = true) ||
                        it.extension.equals("jpg", ignoreCase = true)
                    )
            }
            .sortedByDescending { it.lastModified() }
            .map { file ->
                VaultRecording(
                    fileName = file.name,
                    absolutePath = file.absolutePath,
                    isVideo = file.extension.equals("mp4", ignoreCase = true),
                    sizeBytes = file.length(),
                    createdAtMillis = file.lastModified(),
                    isPhoto = file.extension.equals("jpg", ignoreCase = true)
                )
            }
    }

    fun deleteRecording(path: String): Boolean =
        runCatching { File(path).delete() }.getOrDefault(false)

    suspend fun recordAudioClip(context: Context, durationSeconds: Int = 30): DeviceControlHelper.ActionResult {
        val hasMic = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            return DeviceControlHelper.ActionResult(false, "Microphone permission not granted")
        }

        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outFile = File(recordingsDir(context), "AUD_$stamp.m4a")
        val safeDuration = durationSeconds.coerceIn(5, 300)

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
            if (outFile.exists() && outFile.length() > 100L) {
                DeviceControlHelper.ActionResult(true, "Saved audio (${safeDuration}s): ${outFile.name}")
            } else {
                outFile.delete()
                DeviceControlHelper.ActionResult(false, "Audio file empty — mic may be blocked in background")
            }
        } catch (e: Exception) {
            outFile.delete()
            DeviceControlHelper.ActionResult(false, "Audio recording failed: ${e.message ?: "error"}")
        } finally {
            runCatching { recorder.release() }
        }
    }
}
