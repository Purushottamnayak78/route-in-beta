package com.pulseroutines.app.engine

import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.pulseroutines.app.BuildConfig
import com.pulseroutines.app.MainActivity
import com.pulseroutines.app.PulseRoutinesApp
import com.pulseroutines.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Schedules a lightweight automatic GitHub update check every 1 day via JobScheduler.
 * Enabled by default. Posts a notification ONLY when a newer Route-in release is available.
 */
class AutoUpdateJobService : JobService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters?): Boolean {
        val app = applicationContext as PulseRoutinesApp
        scope.launch {
            try {
                val result = GitHubUpdater.checkForUpdate(BuildConfig.VERSION_NAME)
                result.onSuccess { info ->
                    if (info.isUpdateAvailable) {
                        postUpdateNotification(info.latestTag, info.title)
                    }
                    app.vaultPreferences.markUpdateCheckedNow()
                }
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean = false

    private fun postUpdateNotification(tag: String, title: String) {
        val openIntent = PendingIntent.getActivity(
            this,
            9001,
            Intent(this, MainActivity::class.java).apply {
                putExtra("open_settings_update", true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(this, PulseRoutinesApp.ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_pulse_notification)
            .setContentTitle("Route-in update available: $tag")
            .setContentText("Tap to open Updates & install $title directly inside the app.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        manager.notify(UPDATE_NOTIF_ID, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    companion object {
        private const val OLD_JOB_ID = 4403
        private const val JOB_ID = 4404
        private const val UPDATE_NOTIF_ID = 9303
        const val ONE_DAY_MS = 24L * 60L * 60L * 1000L

        fun syncSchedule(context: Context, enabled: Boolean) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
                ?: return
            // Cancel legacy 3-day job if present
            scheduler.cancel(OLD_JOB_ID)
            if (!enabled) {
                scheduler.cancel(JOB_ID)
                return
            }
            val alreadyScheduled = scheduler.allPendingJobs.any { it.id == JOB_ID }
            if (alreadyScheduled) return

            val component = ComponentName(context, AutoUpdateJobService::class.java)
            val info = JobInfo.Builder(JOB_ID, component)
                .setPeriodic(ONE_DAY_MS)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(true)
                .build()
            runCatching { scheduler.schedule(info) }
        }
    }
}
