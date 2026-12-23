package com.pulseroutines.app.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.pulseroutines.app.LostModeActivity
import com.pulseroutines.app.PulseRoutinesApp
import com.pulseroutines.app.engine.AutoUpdateJobService
import com.pulseroutines.app.focusin.protection.FocusMonitorService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_LOCKED_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return
        val pendingResult = goAsync()
        val app = context.applicationContext as PulseRoutinesApp
        app.appScope.launch {
            try {
                if (app.vaultPreferences.isLostModeActiveFlow.first()) {
                    app.startActivity(LostModeActivity.createIntent(app))
                }
                if (app.focusRepository.hasAnyRunningRule()) {
                    FocusMonitorService.start(app)
                }
                val settings = app.vaultPreferences.appSettingsFlow.first()
                AutoUpdateJobService.syncSchedule(app, settings.autoCheckUpdatesEnabled)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
