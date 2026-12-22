package com.pulseroutines.app.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.pulseroutines.app.PulseRoutinesApp
import com.pulseroutines.app.domain.model.ConditionType
import com.pulseroutines.app.engine.DeviceControlHelper
import com.pulseroutines.app.engine.RoutineExecutorService
import com.pulseroutines.app.engine.TriggerMatcher
import kotlinx.coroutines.launch

class PowerTriggerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val (eventType, label, isLow) = when (intent.action) {
            Intent.ACTION_POWER_CONNECTED -> Triple(ConditionType.CHARGING_CONNECTED, "Charger connected", false)
            Intent.ACTION_BATTERY_LOW -> Triple(ConditionType.BATTERY_LOW, "Battery low", true)
            else -> return
        }
        val pendingResult = goAsync()
        val app = context.applicationContext as PulseRoutinesApp
        app.appScope.launch {
            try {
                val snapshot = DeviceControlHelper.buildCurrentSnapshot(
                    context = app,
                    eventType = eventType,
                    isBatteryLowEvent = isLow
                )
                app.routineRepository.getAllRoutinesOnce()
                    .filter { TriggerMatcher.shouldTrigger(it, snapshot) }
                    .forEach { routine ->
                        RoutineExecutorService.startRoutine(app, routine.id, label)
                    }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
