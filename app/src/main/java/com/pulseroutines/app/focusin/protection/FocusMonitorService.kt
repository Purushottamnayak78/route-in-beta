package com.pulseroutines.app.focusin.protection

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.pulseroutines.app.BlockedActivity
import com.pulseroutines.app.MainActivity
import com.pulseroutines.app.PulseRoutinesApp
import com.pulseroutines.app.R
import com.pulseroutines.app.focusin.domain.ScheduleTimeEvaluator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class FocusMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundSafely(buildNotification("Focus-in shield active", "Monitoring scheduled apps"))
        startMonitorLoop()
        return START_STICKY
    }

    private fun startForegroundSafely(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            }.onFailure {
                runCatching { startForeground(NOTIFICATION_ID, notification) }
            }
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startMonitorLoop() {
        if (monitorJob?.isActive == true) return
        val app = applicationContext as PulseRoutinesApp
        monitorJob = serviceScope.launch {
            while (isActive) {
                val now = app.focusRepository.effectiveNowMillis()
                val rules = app.focusRepository.getAllRulesOnce()
                app.focusRepository.refreshTimeAnchor(rules)

                val latestUnlock = ScheduleTimeEvaluator.getLatestActiveRunningUnlockMillis(rules, now)
                if (latestUnlock == null) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }

                val activeBypassUntil = rules.mapNotNull {
                    ScheduleTimeEvaluator.getActiveBypassUntil(it, now)
                }.maxOrNull()
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (activeBypassUntil != null) {
                    val left = ScheduleTimeEvaluator.formatCountdown(activeBypassUntil - now)
                    nm.notify(
                        NOTIFICATION_ID,
                        buildNotification(
                            title = "5-min pass active • $left left",
                            text = "Apps re-lock automatically when the timer ends"
                        )
                    )
                } else {
                    val remaining = ScheduleTimeEvaluator.formatShortDuration(latestUnlock - now)
                    val unlockLabel = ScheduleTimeEvaluator.formatEpochTime(latestUnlock)
                    nm.notify(
                        NOTIFICATION_ID,
                        buildNotification(
                            title = "Focus-in Shield • $remaining left",
                            text = "Unlocks at $unlockLabel • Edits & uninstall locked"
                        )
                    )
                }

                val fgPkg = app.focusUsageHelper.getCurrentForegroundPackageViaUsageStats()
                if (fgPkg != null && fgPkg != packageName) {
                    val activeWindow = ScheduleTimeEvaluator.getActiveWindowsForPackage(rules, fgPkg, now).firstOrNull()
                    if (activeWindow != null) {
                        val label = app.focusUsageHelper.resolveAppLabel(fgPkg)
                        startActivity(
                            BlockedActivity.createIntent(
                                context = this@FocusMonitorService,
                                displayTitle = label,
                                ruleName = activeWindow.rule.name,
                                windowStartMillis = activeWindow.startMillis,
                                windowEndMillis = activeWindow.endMillis,
                                isTamper = false,
                                tamperMessage = null,
                                ruleId = activeWindow.rule.id,
                                canUseBypass = activeWindow.rule.canUseBypassForWindow(activeWindow.startMillis, now)
                            )
                        )
                    }
                }
                val a11yOn = FocusPermissionHelper.isAccessibilityServiceEnabled(this@FocusMonitorService)
                delay(if (a11yOn) 3_000L else 800L)
            }
        }
    }

    private fun buildNotification(title: String, text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 700, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, PulseRoutinesApp.FOCUS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_pulse_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openIntent)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        private const val NOTIFICATION_ID = 7707

        fun start(context: Context) {
            runCatching {
                ContextCompat.startForegroundService(context, Intent(context, FocusMonitorService::class.java))
            }
        }
    }
}
