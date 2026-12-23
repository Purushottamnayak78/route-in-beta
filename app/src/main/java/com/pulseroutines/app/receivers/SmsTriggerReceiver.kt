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
import com.pulseroutines.app.security.CryptoVault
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
                val all = app.routineRepository.getAllRoutinesOnce()
                val activeModes = all.filter { it.isMode && it.isEnabled }.map { it.name }.toSet()

                val snapshot = DeviceControlHelper.buildCurrentSnapshot(
                    context = app,
                    eventType = ConditionType.SMS_KEYWORD,
                    smsSender = sender,
                    smsBody = body,
                    activeModeNames = activeModes
                )

                val smsRoutines = all.filter { r ->
                    r.isEnabled && r.conditions.any { it.type == ConditionType.SMS_KEYWORD }
                }

                for (routine in smsRoutines) {
                    if (TriggerMatcher.shouldTrigger(routine, snapshot)) {
                        RoutineExecutorService.startRoutine(
                            context = app,
                            routineId = routine.id,
                            triggerLabel = "SMS from $sender",
                            replyPhone = sender
                        )
                    } else {
                        // Log helpful diagnostic ONLY if passphrase matched (so normal SMS never spams history!)
                        val smsConds = routine.conditions.filter { it.type == ConditionType.SMS_KEYWORD }
                        val secretMatched = smsConds.any {
                            CryptoVault.smsMatchesTrigger(
                                smsBody = body,
                                storedSaltBase64 = it.secretSalt,
                                storedHashBase64 = it.secretHash,
                                plainKeywordsRaw = it.textParam,
                                caseSensitive = it.caseSensitive
                            )
                        }
                        if (secretMatched) {
                            val senderAllowed = smsConds.any { CryptoVault.isSenderAllowed(sender, it.trustedSenders) }
                            val reason = when {
                                !senderAllowed -> "Sender $sender is not in trusted senders list"
                                !TriggerMatcher.isCooldownElapsed(routine, snapshot.nowMillis) -> "Cooldown active — wait ${routine.cooldownSeconds}s"
                                else -> "Another IF condition in this rule evaluated to FALSE"
                            }
                            app.routineRepository.logExecution(
                                routineName = routine.name,
                                triggerLabel = "SMS matched keyword (blocked)",
                                summary = reason,
                                isSuccess = false
                            )
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
