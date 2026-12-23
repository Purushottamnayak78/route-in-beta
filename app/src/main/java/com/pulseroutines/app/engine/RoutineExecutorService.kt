package com.pulseroutines.app.engine

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.pulseroutines.app.LostModeActivity
import com.pulseroutines.app.MainActivity
import com.pulseroutines.app.PulseRoutinesApp
import com.pulseroutines.app.R
import com.pulseroutines.app.VideoCaptureActivity
import com.pulseroutines.app.domain.model.ActionType
import com.pulseroutines.app.domain.model.Routine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume

class RoutineExecutorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_ALL) {
            SirenGenerator.stop()
            StandaloneAudioPlayer.stop()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val routineId = intent?.getLongExtra(EXTRA_ROUTINE_ID, -1L) ?: -1L
        val triggerLabel = intent?.getStringExtra(EXTRA_TRIGGER_LABEL) ?: "Manual run"
        val replyPhone = intent?.getStringExtra(EXTRA_REPLY_PHONE).orEmpty()

        startForegroundCompat(buildNotification("Running routine…", triggerLabel))

        scope.launch {
            val app = applicationContext as PulseRoutinesApp
            val routine = app.routineRepository.getRoutineById(routineId)
            if (routine != null) {
                executeRoutine(app, routine, triggerLabel, replyPhone)
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    private data class PreRoutineSnapshot(
        val ringerMode: Int,
        val mediaVol: Int,
        val ringVol: Int,
        val alarmVol: Int,
        val brightness: Int?
    )

    private fun capturePreRoutineState(): PreRoutineSnapshot {
        val am = getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        val brightness = if (android.provider.Settings.System.canWrite(this)) {
            runCatching {
                android.provider.Settings.System.getInt(
                    contentResolver,
                    android.provider.Settings.System.SCREEN_BRIGHTNESS
                )
            }.getOrNull()
        } else null
        return PreRoutineSnapshot(
            ringerMode = runCatching { am.ringerMode }.getOrDefault(android.media.AudioManager.RINGER_MODE_NORMAL),
            mediaVol = runCatching { am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) }.getOrDefault(-1),
            ringVol = runCatching { am.getStreamVolume(android.media.AudioManager.STREAM_RING) }.getOrDefault(-1),
            alarmVol = runCatching { am.getStreamVolume(android.media.AudioManager.STREAM_ALARM) }.getOrDefault(-1),
            brightness = brightness
        )
    }

    private suspend fun restorePreRoutineState(snap: PreRoutineSnapshot, wallpaperChanged: Boolean) {
        val am = getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        runCatching {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (snap.ringerMode != android.media.AudioManager.RINGER_MODE_SILENT || nm.isNotificationPolicyAccessGranted) {
                am.ringerMode = snap.ringerMode
            }
        }
        if (snap.mediaVol >= 0) runCatching { am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, snap.mediaVol, 0) }
        if (snap.ringVol >= 0) runCatching { am.setStreamVolume(android.media.AudioManager.STREAM_RING, snap.ringVol, 0) }
        if (snap.alarmVol >= 0) runCatching { am.setStreamVolume(android.media.AudioManager.STREAM_ALARM, snap.alarmVol, 0) }
        if (snap.brightness != null && android.provider.Settings.System.canWrite(this)) {
            runCatching {
                android.provider.Settings.System.putInt(
                    contentResolver,
                    android.provider.Settings.System.SCREEN_BRIGHTNESS,
                    snap.brightness.coerceIn(0, 255)
                )
            }
        }
        if (wallpaperChanged && WallpaperHelper.hasBackup(this)) {
            runCatching { WallpaperHelper.restoreOriginalWallpaper(this) }
        }
    }

    private suspend fun executeSingleAction(
        app: PulseRoutinesApp,
        routine: Routine,
        profile: com.pulseroutines.app.domain.model.LostModeProfile,
        replyPhone: String,
        action: com.pulseroutines.app.domain.model.RoutineAction
    ): DeviceControlHelper.ActionResult = runCatching {
        when (action.type) {
            ActionType.DELAY -> {
                val waitSec = action.durationSeconds.coerceIn(1, 300)
                delay(waitSec * 1000L)
                DeviceControlHelper.ActionResult(true, "Waited ${waitSec}s")
            }

            ActionType.PLAY_AUDIO_STANDALONE -> {
                val ok = StandaloneAudioPlayer.playAndWait(
                    context = this,
                    uriString = action.uriString,
                    duckMusicPlayer = action.boolValue,
                    maxDurationSeconds = action.durationSeconds
                )
                val suffix = if (action.durationSeconds > 0) " (${action.durationSeconds}s)" else ""
                DeviceControlHelper.ActionResult(ok, if (ok) "Played standalone audio$suffix" else "No audio file picked")
            }

            ActionType.PLAY_SIREN -> {
                val sec = action.durationSeconds.coerceIn(5, 300)
                updateNotification("Emergency Siren", "${sec}s • Tap Stop to silence")
                SirenGenerator.playSiren(this, sec)
                DeviceControlHelper.ActionResult(true, "Siren (${sec}s)")
            }

            ActionType.SET_VOLUME -> DeviceControlHelper.setVolumePercent(this, action.intValue)

            ActionType.SET_RINGER_MODE -> DeviceControlHelper.setRingerMode(this, action.intValue)

            ActionType.SPEAK_TEXT -> {
                speakAndWait(action.textValue.ifBlank { routine.name })
                DeviceControlHelper.ActionResult(true, "Spoke TTS")
            }

            ActionType.SEND_LIVE_LOCATION -> {
                val recipients = LocationSmsResolver.resolveRecipients(
                    mode = action.intValue,
                    predefinedRaw = action.textValue,
                    triggeringSmsSender = replyPhone,
                    fallbackLostModePhone = profile.contactPhone
                )
                DeviceControlHelper.sendLiveLocationSms(
                    context = this,
                    recipients = recipients,
                    includeBatteryAndTime = action.boolValue,
                    ownerName = profile.ownerName
                )
            }

            ActionType.LOCK_SCREEN -> {
                val ok = DeviceControlHelper.lockScreen(this)
                DeviceControlHelper.ActionResult(ok, if (ok) "Locked screen" else "Lock needs Device Admin")
            }

            ActionType.SET_LOST_WALLPAPER -> {
                val ok = WallpaperHelper.applyLostModeWallpaper(this, profile)
                if (ok) app.vaultPreferences.setHasWallpaperBackup(WallpaperHelper.hasBackup(this))
                DeviceControlHelper.ActionResult(ok, if (ok) "Lost wallpaper set" else "Wallpaper failed")
            }

            ActionType.SHOW_LOST_SCREEN -> {
                app.vaultPreferences.setLostModeActive(true)
                startActivity(LostModeActivity.createIntent(this))
                DeviceControlHelper.ActionResult(true, "Return card shown")
            }

            ActionType.RECORD_AUDIO -> {
                val sec = action.durationSeconds.coerceIn(5, 300)
                updateNotification("Recording Audio", "Saving ${sec}s private clip")
                MediaVaultRecorder.recordAudioClip(this, sec)
            }

            ActionType.RECORD_VIDEO -> {
                val sec = action.durationSeconds.coerceIn(3, 180)
                val front = action.intValue == 1
                startActivity(VideoCaptureActivity.createVideoIntent(this, sec, front, routine.name))
                DeviceControlHelper.ActionResult(
                    true,
                    "Started ${sec}s ${if (front) "Front" else "Rear"} video"
                )
            }

            ActionType.TAKE_PHOTO -> {
                val front = action.intValue == 1
                startActivity(VideoCaptureActivity.createPhotoIntent(this, front, routine.name))
                DeviceControlHelper.ActionResult(
                    true,
                    "Started ${if (front) "Front" else "Rear"} photo capture"
                )
            }

            ActionType.OPEN_APP -> DeviceControlHelper.openApp(this, action.textValue)

            ActionType.TOGGLE_FLASHLIGHT -> {
                val mode = if (action.intValue in 0..2) action.intValue else if (action.boolValue) 1 else 0
                val (ok, finalOn) = DeviceControlHelper.toggleFlashlightMode(this, mode)
                DeviceControlHelper.ActionResult(ok, if (ok) "Flashlight ${if (finalOn) "ON" else "OFF"}" else "Flashlight unavailable")
            }

            ActionType.SET_BRIGHTNESS -> DeviceControlHelper.setBrightnessPercent(this, action.intValue)

            ActionType.TOGGLE_BATTERY_SAVER -> DeviceControlHelper.tryEnableBatterySaver(this, action.boolValue)

            ActionType.TOGGLE_DND -> DeviceControlHelper.toggleDnd(this, action.boolValue)

            ActionType.VIBRATE -> {
                DeviceControlHelper.vibrate(this)
                DeviceControlHelper.ActionResult(true, "Vibrated")
            }

            ActionType.SHOW_NOTIFICATION -> {
                postAlertNotification(routine.name, action.textValue.ifBlank { "Routine executed." })
                DeviceControlHelper.ActionResult(true, "Notification sent")
            }

            ActionType.TOGGLE_WIFI -> DeviceControlHelper.setWifi(this, action.boolValue)

            ActionType.TOGGLE_MOBILE_DATA -> DeviceControlHelper.setMobileData(this, action.boolValue)

            ActionType.TOGGLE_LOCATION -> DeviceControlHelper.setLocationEnabled(this, action.boolValue)

            ActionType.OPEN_BLUETOOTH_PANEL -> DeviceControlHelper.openBluetoothSettings(this)
        }
    }.getOrElse { err ->
        DeviceControlHelper.ActionResult(false, "${action.type.displayName} error: ${err.message ?: "failed"}")
    }

    private suspend fun executeRoutine(
        app: PulseRoutinesApp,
        routine: Routine,
        triggerLabel: String,
        replyPhone: String
    ) {
        val results = mutableListOf<DeviceControlHelper.ActionResult>()
        app.routineRepository.markTriggered(routine.id)
        val profile = app.vaultPreferences.getLostModeProfile()
        val preSnapshot = if (routine.endBehavior == com.pulseroutines.app.domain.model.EndBehavior.RESTORE_PREVIOUS) {
            capturePreRoutineState()
        } else null
        var wallpaperChanged = false

        for (action in routine.actions) {
            updateNotification(routine.name, action.label.ifBlank { action.type.displayName })
            val res = executeSingleAction(app, routine, profile, replyPhone, action)
            if (action.type == ActionType.SET_LOST_WALLPAPER && res.ok) wallpaperChanged = true
            results.add(res)
        }

        // Apply post-routine behavior ("After routine ends")
        when (routine.endBehavior) {
            com.pulseroutines.app.domain.model.EndBehavior.KEEP_CHANGES -> Unit
            com.pulseroutines.app.domain.model.EndBehavior.RESTORE_PREVIOUS -> {
                if (preSnapshot != null) {
                    restorePreRoutineState(preSnapshot, wallpaperChanged)
                    results.add(DeviceControlHelper.ActionResult(true, "Reverted earlier state"))
                }
            }
            com.pulseroutines.app.domain.model.EndBehavior.RUN_FOLLOWUP -> {
                routine.followUpAction?.let { followUp ->
                    updateNotification(routine.name, "Follow-up: ${followUp.label.ifBlank { followUp.type.displayName }}")
                    results.add(executeSingleAction(app, routine, profile, replyPhone, followUp))
                }
            }
        }

        val allOk = results.isNotEmpty() && results.all { it.ok }
        val summary = results.joinToString(" • ") { it.message }.ifBlank { "No actions configured" }

        app.routineRepository.logExecution(
            routineName = routine.name,
            triggerLabel = triggerLabel,
            summary = summary,
            isSuccess = allOk
        )

        if (!allOk) {
            postAlertNotification("Action needed: ${routine.name}", summary)
        }
    }

    private suspend fun speakAndWait(text: String) = suspendCancellableCoroutine { cont ->
        var tts: TextToSpeech? = null
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "routein_tts")
            }
            if (cont.isActive) cont.resume(Unit)
        }
        cont.invokeOnCancellation { runCatching { tts?.stop(); tts?.shutdown() } }
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val ok = runCatching {
                startForeground(
                    RUNNER_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            }.isSuccess
            if (!ok) {
                runCatching { startForeground(RUNNER_NOTIFICATION_ID, notification) }
            }
        } else {
            startForeground(RUNNER_NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(title: String, text: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(RUNNER_NOTIFICATION_ID, buildNotification(title, text))
    }

    private fun buildNotification(title: String, text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, RoutineExecutorService::class.java).apply { action = ACTION_STOP_ALL },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, PulseRoutinesApp.RUNNER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_pulse_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    private fun postAlertNotification(title: String, body: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(this, PulseRoutinesApp.ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_pulse_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        manager.notify((System.currentTimeMillis() and 0xFFFF).toInt(), notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    companion object {
        const val ACTION_STOP_ALL = "com.pulseroutines.app.ACTION_STOP_ALL"
        private const val EXTRA_ROUTINE_ID = "extra_routine_id"
        private const val EXTRA_TRIGGER_LABEL = "extra_trigger_label"
        private const val EXTRA_REPLY_PHONE = "extra_reply_phone"
        private const val RUNNER_NOTIFICATION_ID = 8100

        fun startRoutine(context: Context, routineId: Long, triggerLabel: String, replyPhone: String = "") {
            val intent = Intent(context, RoutineExecutorService::class.java).apply {
                putExtra(EXTRA_ROUTINE_ID, routineId)
                putExtra(EXTRA_TRIGGER_LABEL, triggerLabel)
                putExtra(EXTRA_REPLY_PHONE, replyPhone)
            }
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun stopActive(context: Context) {
            val intent = Intent(context, RoutineExecutorService::class.java).apply {
                action = ACTION_STOP_ALL
            }
            runCatching { context.startService(intent) }
        }
    }
}
