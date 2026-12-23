package com.pulseroutines.app.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.pulseroutines.app.BuildConfig
import com.pulseroutines.app.PulseRoutinesApp
import com.pulseroutines.app.engine.AutoUpdateJobService
import com.pulseroutines.app.engine.GitHubUpdater
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Fires automatically every morning around 7:30 AM local time.
 * Checks GitHub Releases, downloads the newest APK, and installs it via PackageInstaller
 * using USER_ACTION_NOT_REQUIRED on Android 12+ when auto-update is enabled.
 */
class MorningUpdateAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as PulseRoutinesApp
        app.appScope.launch {
            try {
                val settings = app.vaultPreferences.appSettingsFlow.first()
                if (!settings.autoCheckUpdatesEnabled) return@launch

                val info = GitHubUpdater.checkForUpdate(BuildConfig.VERSION_NAME).getOrNull()
                app.vaultPreferences.markUpdateCheckedNow()
                if (info != null && info.isUpdateAvailable) {
                    GitHubUpdater.downloadAndInstallSilently(app, info)
                }
            } finally {
                // Re-arm for next morning (and keep JobScheduler synced)
                runCatching { AutoUpdateJobService.scheduleMorningAlarm(app) }
                pending.finish()
            }
        }
    }
}
