package com.pulseroutines.app.receivers

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import androidx.core.app.NotificationCompat
import com.pulseroutines.app.MainActivity
import com.pulseroutines.app.PulseRoutinesApp
import com.pulseroutines.app.R

/**
 * Receives PackageInstaller session commit results for Route-in silent self-updates.
 * - On Android 12+ when Route-in is its own installer of record, updates apply silently with zero taps.
 * - If Android still requests confirmation (first self-update or OEM policy), posts/opens the prompt cleanly.
 */
class UpdateInstallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
        val tag = intent.getStringExtra(EXTRA_TAG).orEmpty().ifBlank { "latest" }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                } ?: return
                confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

                // Try launching directly when foregrounded, and always post notification for background safety
                runCatching { context.startActivity(confirmIntent) }
                val pending = PendingIntent.getActivity(
                    context, 9308, confirmIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val notif = NotificationCompat.Builder(context, PulseRoutinesApp.ALERT_CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_pulse_notification)
                    .setContentTitle("Route-in $tag ready to install")
                    .setContentText("Tap once to confirm (future morning updates install automatically).")
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setContentIntent(pending)
                    .build()
                nm.notify(NOTIF_ID, notif)
            }

            PackageInstaller.STATUS_SUCCESS -> {
                val open = PendingIntent.getActivity(
                    context, 9309, Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val notif = NotificationCompat.Builder(context, PulseRoutinesApp.ALERT_CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_pulse_notification)
                    .setContentTitle("Route-in updated to $tag")
                    .setContentText("Installed automatically in the background.")
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setAutoCancel(true)
                    .setContentIntent(open)
                    .build()
                nm.notify(NOTIF_ID, notif)
            }

            else -> {
                if (status != PackageInstaller.STATUS_FAILURE_ABORTED) {
                    val notif = NotificationCompat.Builder(context, PulseRoutinesApp.ALERT_CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_pulse_notification)
                        .setContentTitle("Auto-update skipped ($tag)")
                        .setContentText(message.ifBlank { "Open Updates to retry." })
                        .setPriority(NotificationCompat.PRIORITY_LOW)
                        .setAutoCancel(true)
                        .build()
                    nm.notify(NOTIF_ID, notif)
                }
            }
        }
    }

    companion object {
        const val EXTRA_TAG = "extra_update_tag"
        private const val NOTIF_ID = 9310
    }
}
