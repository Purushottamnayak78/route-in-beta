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

    private suspend fun executeRoutine(
        app: PulseRoutinesApp,
        routine: Routine,
        triggerLabel: String,
        replyPhone: String
    ) {
        val summaryParts = mutableListOf<String>()
        app.routineRepository.markTriggered(routine.id)
        val profile = app.vaultPreferences.getLostModeProfile()

        for (action in routine.actions) {
            updateNotification(routine.name, action.label.ifBlank { action.type.displayName })
            when (action.type) {
                ActionType.DELAY -> {
                    val waitSec = action.durationSeconds.coerceIn(1, 300)
                    delay(waitSec * 1000L)
                    summaryParts.add("Waited ${waitSec}s")
                }

                ActionType.PLAY_AUDIO_STANDALONE -> {
                    val ok = StandaloneAudioPlayer.playAndWait(this, action.uriString, action.boolValue)
                    summaryParts.add(if (ok) "Played standalone audio" else "No audio file picked")
                }

                ActionType.PLAY_SIREN -> {
                    val sec = action.durationSeconds.coerceIn(5, 300)
                    updateNotification("Emergency Siren", "${sec}s • Tap Stop to silence")
                    SirenGenerator.playSiren(this, sec)
                    summaryParts.add("Siren (${sec}s)")
                }

                ActionType.SET_VOLUME -> {
                    summaryParts.add(DeviceControlHelper.setVolumePercent(this, action.intValue))
                }

                ActionType.SET_RINGER_MODE -> {
                    summaryParts.add(DeviceControlHelper.setRingerMode(this, action.intValue))
                }

                ActionType.SPEAK_TEXT -> {
                    speakAndWait(action.textValue.ifBlank { routine.name })
                    summaryParts.add("Spoke TTS")
                }

                ActionType.SEND_LIVE_LOCATION -> {
                    val recipients = LocationSmsResolver.resolveRecipients(
                        mode = action.intValue,
                        predefinedRaw = action.textValue,
                        triggeringSmsSender = replyPhone,
                        fallbackLostModePhone = profile.contactPhone
                    )
                    summaryParts.add(
                        DeviceControlHelper.sendLiveLocationSms(
                            context = this,
                            recipients = recipients,
                            includeBatteryAndTime = action.boolValue,
                            ownerName = profile.ownerName
                        )
                    )
                }

                ActionType.LOCK_SCREEN -> {
                    val ok = DeviceControlHelper.lockScreen(this)
                    summaryParts.add(if (ok) "Locked screen" else "Lock needs Device Admin")
                }

                ActionType.SET_LOST_WALLPAPER -> {
                    val ok = WallpaperHelper.applyLostModeWallpaper(this, profile)
                    if (ok) app.vaultPreferences.setHasWallpaperBackup(WallpaperHelper.hasBackup(this))
                    summaryParts.add(if (ok) "Lost wallpaper set" else "Wallpaper failed")
                }

                ActionType.SHOW_LOST_SCREEN -> {
                    app.vaultPreferences.setLostModeActive(true)
                    startActivity(LostModeActivity.createIntent(this))
                    summaryParts.add("Return card shown")
                }

                ActionType.RECORD_AUDIO -> {
                    val sec = action.durationSeconds.coerceIn(5, 180)
                    updateNotification("Recording Audio", "Saving ${sec}s private clip")
                    summaryParts.add(MediaVaultRecorder.recordAudioClip(this, sec))
                }

                ActionType.RECORD_VIDEO -> {
                    val sec = action.durationSeconds.coerceIn(5, 60)
                    startActivity(VideoCaptureActivity.createIntent(this, sec))
                    summaryParts.add("Opened video capture")
                }

                ActionType.OPEN_APP -> {
                    summaryParts.add(DeviceControlHelper.openApp(this, action.textValue))
                }

                ActionType.TOGGLE_FLASHLIGHT -> {
                    val mode = if (action.intValue in 0..2) action.intValue else if (action.boolValue) 1 else 0
                    val (ok, finalOn) = DeviceControlHelper.toggleFlashlightMode(this, mode)
                    summaryParts.add(if (ok) "Flashlight ${if (finalOn) "ON" else "OFF"}" else "Flashlight unavailable")
                }

                ActionType.SET_BRIGHTNESS -> {
                    summaryParts.add(DeviceControlHelper.setBrightnessPercent(this, action.intValue))
                }

                ActionType.TOGGLE_BATTERY_SAVER -> {
                    summaryParts.add(DeviceControlHelper.tryEnableBatterySaver(this))
                }

                ActionType.TOGGLE_DND -> {
                    summaryParts.add(DeviceControlHelper.toggleDnd(this, action.boolValue))
                }

                ActionType.VIBRATE -> {
                    DeviceControlHelper.vibrate(this)
                    summaryParts.add("Vibrated")
                }

                ActionType.SHOW_NOTIFICATION -> {
                    postAlertNotification(routine.name, action.textValue.ifBlank { "Routine executed." })
                    summaryParts.add("Notification sent")
                }

                ActionType.TOGGLE_WIFI_DATA -> {
                    summaryParts.add(DeviceControlHelper.tryEnableWifiAndData(this))
                }

                ActionType.OPEN_BLUETOOTH_PANEL -> {
                    summaryParts.add(DeviceControlHelper.openBluetoothSettings(this))
                }
            }
        }

        app.routineRepository.logExecution(
            routineName = routine.name,
            triggerLabel = triggerLabel,
            summary = summaryParts.joinToString(" • ").ifBlank { "Completed" },
            isSuccess = true
        )
    }

    private suspend fun speakAndWait(text: String) = suspendCancellableCoroutine { cont ->
        var tts: TextToSpeech? = null
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pulse_tts")
            }
            if (cont.isActive) cont.resume(Unit)
        }
        cont.invokeOnCancellation { runCatching { tts?.stop(); tts?.shutdown() } }
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(RUNNER_NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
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
