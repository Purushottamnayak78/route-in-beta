package com.pulseroutines.app.focusin.protection

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.pulseroutines.app.PulseRoutinesApp
import kotlinx.coroutines.launch

class FocusTimeChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_TIME_CHANGED && action != Intent.ACTION_TIMEZONE_CHANGED) return
        val pending = goAsync()
        val app = context.applicationContext as PulseRoutinesApp
        app.appScope.launch {
            try {
                if (app.focusRepository.hasAnyActiveStrictLock()) {
                    FocusMonitorService.start(app)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
