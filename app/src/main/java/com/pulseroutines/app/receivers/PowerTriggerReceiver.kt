package com.pulseroutines.app.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.pulseroutines.app.PulseRoutinesApp
import com.pulseroutines.app.domain.model.TriggerType
import com.pulseroutines.app.engine.RoutineExecutorService
import com.pulseroutines.app.engine.TriggerMatcher
import kotlinx.coroutines.launch

class PowerTriggerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val type = when (intent.action) {
            Intent.ACTION_POWER_CONNECTED -> TriggerType.CHARGING_CONNECTED
            Intent.ACTION_BATTERY_LOW -> TriggerType.BATTERY_LOW
            else -> return
        }
        val label = if (type == TriggerType.CHARGING_CONNECTED) "Charger connected" else "Battery low"
        val pendingResult = goAsync()
        val app = context.applicationContext as PulseRoutinesApp
        app.appScope.launch {
            try {
                val now = System.currentTimeMillis()
                val routines = app.routineRepository.getAllRoutinesOnce()
                routines
                    .filter { TriggerMatcher.matchesSimpleTrigger(it, type, now) }
                    .forEach { routine ->
                        RoutineExecutorService.startRoutine(
                            context = app,
                            routineId = routine.id,
                            triggerLabel = label
                        )
                    }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
