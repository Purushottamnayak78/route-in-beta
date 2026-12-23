package com.pulseroutines.app.receivers

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import com.pulseroutines.app.PulseRoutinesApp
import com.pulseroutines.app.focusin.domain.ScheduleTimeEvaluator
import kotlinx.coroutines.runBlocking

/**
 * Minimal Device Admin receiver supporting:
 * 1) <force-lock /> for Lost Mode routines
 * 2) Anti-uninstall protection during any running Focus-in schedule.
 * Requests zero wipe or password-reset policies.
 */
class RoutineDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        val app = context.applicationContext as? PulseRoutinesApp
            ?: return super.onDisableRequested(context, intent) ?: "Disabling Device Admin will turn off Route-in protection."
        val hasLock = runCatching {
            runBlocking {
                val rules = app.focusRepository.getAllRulesOnce()
                val now = app.focusRepository.effectiveNowMillis()
                ScheduleTimeEvaluator.hasAnyRunningRule(rules, now)
            }
        }.getOrDefault(false)

        return if (hasLock) {
            "A Focus-in schedule is currently running! Disabling Device Admin or uninstalling Route-in is locked until your schedule finishes."
        } else {
            "Disabling Device Admin will turn off Lost Mode screen locking and Focus-in anti-uninstall protection."
        }
    }
}
