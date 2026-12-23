package com.pulseroutines.app.engine

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.pulseroutines.app.BuildConfig
import com.pulseroutines.app.PulseRoutinesApp
import com.pulseroutines.app.receivers.MorningUpdateAlarmReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Schedules an automatic morning update check + silent self-update (enabled by default).
 * Uses BOTH AlarmManager (~7:30 AM local time daily) AND JobScheduler daily fallback.
 */
class AutoUpdateJobService : JobService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters?): Boolean {
        val app = applicationContext as PulseRoutinesApp
        scope.launch {
            try {
                val settings = app.vaultPreferences.appSettingsFlow.first()
                if (!settings.autoCheckUpdatesEnabled) return@launch

                val result = GitHubUpdater.checkForUpdate(BuildConfig.VERSION_NAME)
                result.onSuccess { info ->
                    app.vaultPreferences.markUpdateCheckedNow()
                    if (info.isUpdateAvailable) {
                        GitHubUpdater.downloadAndInstallSilently(app, info)
                    }
                }
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean = false

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    companion object {
        private const val LEGACY_JOB_3D = 4403
        private const val LEGACY_JOB_1D = 4404
        private const val JOB_ID = 4405
        private const val ALARM_REQ_CODE = 4406
        const val ONE_DAY_MS = 24L * 60L * 60L * 1000L

        fun syncSchedule(context: Context, enabled: Boolean) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            scheduler?.cancel(LEGACY_JOB_3D)
            scheduler?.cancel(LEGACY_JOB_1D)
            if (!enabled) {
                scheduler?.cancel(JOB_ID)
                cancelMorningAlarm(context)
                return
            }

            scheduleMorningAlarm(context)

            if (scheduler != null && scheduler.allPendingJobs.none { it.id == JOB_ID }) {
                val component = ComponentName(context, AutoUpdateJobService::class.java)
                val info = JobInfo.Builder(JOB_ID, component)
                    .setPeriodic(ONE_DAY_MS)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPersisted(true)
                    .build()
                runCatching { scheduler.schedule(info) }
            }
        }

        fun scheduleMorningAlarm(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pi = PendingIntent.getBroadcast(
                context,
                ALARM_REQ_CODE,
                Intent(context, MorningUpdateAlarmReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 21)
                set(Calendar.MINUTE, 45)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis() + 15_000L) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            runCatching {
                val canExact = android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S ||
                    am.canScheduleExactAlarms()
                if (canExact) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
                }
            }
        }

        private fun cancelMorningAlarm(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pi = PendingIntent.getBroadcast(
                context,
                ALARM_REQ_CODE,
                Intent(context, MorningUpdateAlarmReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            runCatching { am.cancel(pi) }
        }
    }
}
