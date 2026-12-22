package com.pulseroutines.app.data.repository

import com.pulseroutines.app.data.local.ExecutionLogDao
import com.pulseroutines.app.data.local.ExecutionLogEntity
import com.pulseroutines.app.data.local.RoutineDao
import com.pulseroutines.app.data.local.RoutineEntity
import com.pulseroutines.app.data.preferences.VaultPreferences
import com.pulseroutines.app.domain.model.ActionType
import com.pulseroutines.app.domain.model.Routine
import com.pulseroutines.app.domain.model.RoutineAction
import com.pulseroutines.app.domain.model.TriggerType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoutineRepository(
    private val routineDao: RoutineDao,
    private val logDao: ExecutionLogDao,
    private val vaultPreferences: VaultPreferences
) {
    val routinesFlow: Flow<List<Routine>> =
        routineDao.observeAll().map { list -> list.map { it.toDomain() } }

    val logsFlow: Flow<List<ExecutionLogEntity>> = logDao.observeRecent()

    suspend fun getAllRoutinesOnce(): List<Routine> =
        routineDao.getAllOnce().map { it.toDomain() }

    suspend fun getRoutineById(id: Long): Routine? =
        routineDao.getById(id)?.toDomain()

    suspend fun saveRoutine(routine: Routine): Long {
        val entity = RoutineEntity.fromDomain(routine)
        return if (routine.id == 0L) {
            routineDao.insert(entity)
        } else {
            routineDao.update(entity)
            routine.id
        }
    }

    suspend fun toggleRoutine(id: Long, enabled: Boolean) {
        val existing = routineDao.getById(id) ?: return
        routineDao.update(existing.copy(isEnabled = enabled))
    }

    suspend fun markTriggered(id: Long, timestampMillis: Long = System.currentTimeMillis()) {
        routineDao.updateLastTriggered(id, timestampMillis)
    }

    suspend fun deleteRoutine(routine: Routine) {
        routineDao.delete(RoutineEntity.fromDomain(routine))
    }

    suspend fun logExecution(
        routineName: String,
        triggerLabel: String,
        summary: String,
        isSuccess: Boolean = true
    ) {
        logDao.insert(
            ExecutionLogEntity(
                routineName = routineName,
                triggerLabel = triggerLabel,
                summary = summary,
                isSuccess = isSuccess,
                timestampMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearLogs() {
        logDao.clearAll()
    }

    suspend fun seedStarterRoutinesIfNeeded() {
        if (vaultPreferences.hasSeededDefaults()) return
        val existing = routineDao.getAllOnce()
        if (existing.isEmpty()) {
            // 1. Standalone Android Auto audio clip (does NOT open/hijack music player)
            routineDao.insert(
                RoutineEntity.fromDomain(
                    Routine(
                        name = "Car Welcome Audio",
                        description = "Waits 2s after Android Auto connects, plays your custom audio clip standalone, then lets your music player resume.",
                        iconKey = "car",
                        isEnabled = false,
                        triggerType = TriggerType.ANDROID_AUTO_CONNECTED,
                        cooldownSeconds = 60,
                        actions = listOf(
                            RoutineAction(ActionType.DELAY, durationSeconds = 2, label = "Wait 2 sec"),
                            RoutineAction(
                                ActionType.PLAY_AUDIO_STANDALONE,
                                durationSeconds = 0,
                                label = "Pick your audio file"
                            )
                        )
                    )
                )
            )

            // 2. Anti-Theft / Lost Phone Emergency SMS Suite
            routineDao.insert(
                RoutineEntity.fromDomain(
                    Routine(
                        name = "Lost Phone Rescue",
                        description = "Secret SMS sends live GPS link, locks screen, sets max volume, shows return wallpaper, sounds 2-min siren, and records 30s audio.",
                        iconKey = "shield",
                        isEnabled = false,
                        triggerType = TriggerType.SMS_KEYWORD,
                        cooldownSeconds = 45,
                        actions = listOf(
                            RoutineAction(ActionType.SEND_LIVE_LOCATION, label = "Reply live GPS SMS"),
                            RoutineAction(ActionType.LOCK_SCREEN, label = "Force lock screen"),
                            RoutineAction(ActionType.MAX_VOLUME, label = "All volumes 100%"),
                            RoutineAction(ActionType.SET_LOST_WALLPAPER, label = "Return-me wallpaper"),
                            RoutineAction(ActionType.SHOW_LOST_SCREEN, label = "Lock screen owner card"),
                            RoutineAction(ActionType.TOGGLE_BATTERY_SAVER, label = "Battery Saver"),
                            RoutineAction(ActionType.TOGGLE_WIFI_DATA, label = "Wi-Fi & Data panel"),
                            RoutineAction(ActionType.PLAY_SIREN, durationSeconds = 120, label = "2-min alarm siren"),
                            RoutineAction(ActionType.RECORD_AUDIO, durationSeconds = 30, label = "30s private audio clip")
                        )
                    )
                )
            )

            // 3. Battery Saver quick automation
            routineDao.insert(
                RoutineEntity.fromDomain(
                    Routine(
                        name = "Low Battery Shield",
                        description = "Prompts Battery Saver and sends an alert when battery drops low.",
                        iconKey = "battery",
                        isEnabled = true,
                        triggerType = TriggerType.BATTERY_LOW,
                        cooldownSeconds = 300,
                        actions = listOf(
                            RoutineAction(ActionType.TOGGLE_BATTERY_SAVER, label = "Battery Saver"),
                            RoutineAction(
                                ActionType.SHOW_NOTIFICATION,
                                textValue = "Battery is low — enable Battery Saver to stretch runtime."
                            )
                        )
                    )
                )
            )
        }
        vaultPreferences.markSeededDefaults()
    }
}
