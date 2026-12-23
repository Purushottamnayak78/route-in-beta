package com.pulseroutines.app.receivers

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.pulseroutines.app.PulseRoutinesApp
import com.pulseroutines.app.domain.model.ConditionType
import com.pulseroutines.app.engine.DeviceControlHelper
import com.pulseroutines.app.engine.RoutineExecutorService
import com.pulseroutines.app.engine.TriggerMatcher
import kotlinx.coroutines.launch

/**
 * Real NotificationListenerService powering the "Notification received" IF condition.
 * Reads incoming notification app label, package name, title, and body text locally
 * (never leaves the phone, ignores Route-in's own notifications to prevent loops).
 */
class RouteInNotificationListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val posted = sbn ?: return
        val pkg = posted.packageName.orEmpty()
        if (pkg.isBlank() || pkg == packageName) return
        if (posted.isOngoing) return

        val extras = posted.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()

        val appLabel = runCatching {
            val ai = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(ai).toString()
        }.getOrDefault(pkg)

        val combinedText = listOf(appLabel, pkg, title, text, bigText, subText)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        if (combinedText.isBlank()) return

        val app = applicationContext as? PulseRoutinesApp ?: return
        app.appScope.launch {
            val all = app.routineRepository.getAllRoutinesOnce()
            val activeModes = all.filter { it.isMode && it.isEnabled }.map { it.name }.toSet()

            val snapshot = DeviceControlHelper.buildCurrentSnapshot(
                context = app,
                eventType = ConditionType.NOTIFICATION_RECEIVED,
                notificationText = combinedText,
                activeModeNames = activeModes
            )

            all.filter { TriggerMatcher.shouldTrigger(it, snapshot) }
                .forEach { routine ->
                    RoutineExecutorService.startRoutine(
                        context = app,
                        routineId = routine.id,
                        triggerLabel = "Notification: $appLabel" + if (title.isNotBlank()) " — $title" else ""
                    )
                }
        }
    }
}
