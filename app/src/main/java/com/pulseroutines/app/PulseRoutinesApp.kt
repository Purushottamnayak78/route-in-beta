package com.pulseroutines.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.pulseroutines.app.data.local.PulseDatabase
import com.pulseroutines.app.data.preferences.VaultPreferences
import com.pulseroutines.app.data.repository.RoutineRepository
import com.pulseroutines.app.engine.AutoUpdateJobService
import com.pulseroutines.app.engine.DeviceControlHelper
import com.pulseroutines.app.engine.SensorMonitorService
import com.pulseroutines.app.focusin.data.FocusDatabase
import com.pulseroutines.app.focusin.data.FocusRepository
import com.pulseroutines.app.focusin.data.FocusUsageHelper
import com.pulseroutines.app.focusin.data.ShieldPreferences
import com.pulseroutines.app.focusin.protection.FocusMonitorService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PulseRoutinesApp : Application() {

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: PulseDatabase
        private set

    lateinit var vaultPreferences: VaultPreferences
        private set

    lateinit var routineRepository: RoutineRepository
        private set

    lateinit var focusDatabase: FocusDatabase
        private set

    lateinit var shieldPreferences: ShieldPreferences
        private set

    lateinit var focusRepository: FocusRepository
        private set

    lateinit var focusUsageHelper: FocusUsageHelper
        private set

    override fun onCreate() {
        super.onCreate()
        database = PulseDatabase.getInstance(this)
        vaultPreferences = VaultPreferences(this)
        routineRepository = RoutineRepository(
            routineDao = database.routineDao(),
            logDao = database.logDao(),
            historyDao = database.changeHistoryDao()
        )

        focusDatabase = FocusDatabase.getInstance(this)
        shieldPreferences = ShieldPreferences(this)
        focusRepository = FocusRepository(
            context = this,
            ruleDao = focusDatabase.ruleDao(),
            attemptDao = focusDatabase.attemptDao(),
            preferences = shieldPreferences
        )
        focusUsageHelper = FocusUsageHelper(this)

        createNotificationChannels()
        DeviceControlHelper.registerTorchCallback(this)

        appScope.launch {
            SensorMonitorService.syncWithRoutines(
                this@PulseRoutinesApp,
                routineRepository.getAllRoutinesOnce()
            )
            val settings = vaultPreferences.appSettingsFlow.first()
            AutoUpdateJobService.syncSchedule(this@PulseRoutinesApp, settings.autoCheckUpdatesEnabled)
            if (focusRepository.hasAnyActiveStrictLock()) {
                FocusMonitorService.start(this@PulseRoutinesApp)
            }
            // Silently refresh Discovery templates in background so published changes reflect immediately
            runCatching {
                com.pulseroutines.app.engine.DiscoveryCatalogRepository.fetchLiveOrFallback(this@PulseRoutinesApp)
            }
        }
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val runner = NotificationChannel(
            RUNNER_CHANNEL_ID,
            getString(R.string.channel_runner_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.channel_runner_desc)
            setShowBadge(false)
        }
        val alerts = NotificationChannel(
            ALERT_CHANNEL_ID,
            getString(R.string.channel_alert_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = getString(R.string.channel_alert_desc)
        }
        val focus = NotificationChannel(
            FOCUS_CHANNEL_ID,
            getString(R.string.channel_focus_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.channel_focus_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(runner)
        manager.createNotificationChannel(alerts)
        manager.createNotificationChannel(focus)
    }

    companion object {
        const val RUNNER_CHANNEL_ID = "pulse_runner_channel"
        const val ALERT_CHANNEL_ID = "pulse_alert_channel"
        const val FOCUS_CHANNEL_ID = "focus_in_shield_channel"
    }
}
