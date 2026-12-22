package com.pulseroutines.app.data.repository

import com.pulseroutines.app.data.local.ExecutionLogDao
import com.pulseroutines.app.data.local.ExecutionLogEntity
import com.pulseroutines.app.data.local.RoutineDao
import com.pulseroutines.app.data.local.RoutineEntity
import com.pulseroutines.app.domain.model.ActionType
import com.pulseroutines.app.domain.model.ConditionType
import com.pulseroutines.app.domain.model.MatchMode
import com.pulseroutines.app.domain.model.Routine
import com.pulseroutines.app.domain.model.RoutineAction
import com.pulseroutines.app.domain.model.RoutineCondition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Stores user-created Modes & Routines cleanly with NO forced pre-seeded clutter.
 * Optional inspiration templates live in [OptionalTemplates] for users to import manually.
 */
class RoutineRepository(
    private val routineDao: RoutineDao,
    private val logDao: ExecutionLogDao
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
}

/**
 * Optional Discover templates — never auto-added to your Routines list unless tapped!
 */
object OptionalTemplates {
    fun all(): List<Routine> = listOf(
        Routine(
            name = "Car Welcome Audio",
            description = "Android Auto connected → wait 2s → play audio clip standalone (music resumes after).",
            iconKey = "car",
            isEnabled = false,
            conditionMatchMode = MatchMode.ALL,
            conditions = listOf(RoutineCondition(ConditionType.ANDROID_AUTO_CONNECTED)),
            actions = listOf(
                RoutineAction(ActionType.DELAY, durationSeconds = 2, label = "Wait 2s"),
                RoutineAction(ActionType.PLAY_AUDIO_STANDALONE, label = "Pick audio file")
            )
        ),
        Routine(
            name = "Lost Phone Rescue",
            description = "Secret SMS → live GPS reply, lock screen, max volume, temp wallpaper, 2-min siren, 30s audio.",
            iconKey = "shield",
            isEnabled = false,
            conditionMatchMode = MatchMode.ALL,
            conditions = listOf(RoutineCondition(ConditionType.SMS_KEYWORD)),
            actions = listOf(
                RoutineAction(ActionType.SEND_LIVE_LOCATION, intValue = 2, boolValue = true, label = "GPS SMS → sender + saved"),
                RoutineAction(ActionType.LOCK_SCREEN, label = "Lock screen"),
                RoutineAction(ActionType.SET_VOLUME, intValue = 100, label = "Volume 100%"),
                RoutineAction(ActionType.SET_LOST_WALLPAPER, label = "Lost wallpaper"),
                RoutineAction(ActionType.SHOW_LOST_SCREEN, label = "Return card"),
                RoutineAction(ActionType.TOGGLE_BATTERY_SAVER, label = "Power saving"),
                RoutineAction(ActionType.TOGGLE_WIFI_DATA, label = "Wi-Fi & Data"),
                RoutineAction(ActionType.PLAY_SIREN, durationSeconds = 120, label = "Siren 2m"),
                RoutineAction(ActionType.RECORD_AUDIO, durationSeconds = 30, label = "Record 30s")
            )
        ),
        Routine(
            name = "Night Battery Saver",
            description = "Time 11 PM–6 AM AND Battery below 30% → Power saving + DND.",
            iconKey = "battery",
            isEnabled = false,
            conditionMatchMode = MatchMode.ALL,
            conditions = listOf(
                RoutineCondition(ConditionType.TIME_PERIOD, startMinute = 23 * 60, endMinute = 6 * 60),
                RoutineCondition(ConditionType.BATTERY_BELOW, intParam = 30)
            ),
            actions = listOf(
                RoutineAction(ActionType.TOGGLE_BATTERY_SAVER, label = "Power saving"),
                RoutineAction(ActionType.TOGGLE_DND, boolValue = true, label = "DND on")
            )
        ),
        Routine(
            name = "Sleep Mode",
            description = "Silent sound mode, low brightness, and Do Not Disturb.",
            isMode = true,
            iconKey = "sleep",
            isEnabled = false,
            conditionMatchMode = MatchMode.ALL,
            conditions = listOf(
                RoutineCondition(ConditionType.TIME_PERIOD, startMinute = 22 * 60 + 30, endMinute = 6 * 60 + 30)
            ),
            actions = listOf(
                RoutineAction(ActionType.SET_RINGER_MODE, intValue = 1, label = "Vibrate"),
                RoutineAction(ActionType.SET_BRIGHTNESS, intValue = 15, label = "Brightness 15%"),
                RoutineAction(ActionType.TOGGLE_DND, boolValue = true, label = "DND on")
            )
        )
    )
}
