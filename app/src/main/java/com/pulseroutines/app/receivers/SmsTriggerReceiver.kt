package com.pulseroutines.app.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.pulseroutines.app.PulseRoutinesApp
import com.pulseroutines.app.domain.model.ConditionType
import com.pulseroutines.app.engine.DeviceControlHelper
import com.pulseroutines.app.engine.RoutineExecutorService
import com.pulseroutines.app.engine.TriggerMatcher
import kotlinx.coroutines.launch

class SmsTriggerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return

        val sender = messages.firstOrNull()?.originatingAddress.orEmpty()
        val body = messages.joinToString("") { it.messageBody.orEmpty() }
        if (body.isBlank()) return

        val pendingResult = goAsync()
        val app = context.applicationContext as PulseRoutinesApp
        app.appScope.launch {
            try {
                val snapshot = DeviceControlHelper.buildCurrentSnapshot(
                    context = app,
                    eventType = ConditionType.SMS_KEYWORD,
                    smsSender = sender,
                    smsBody = body
                )
                app.routineRepository.getAllRoutinesOnce()
                    .filter { TriggerMatcher.shouldTrigger(it, snapshot) }
                    .forEach { routine ->
                        RoutineExecutorService.startRoutine(
                            context = app,
                            routineId = routine.id,
                            triggerLabel = "Secret SMS from $sender",
                            replyPhone = sender
                        )
                    }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
