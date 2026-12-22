package com.pulseroutines.app.data.repository

import com.pulseroutines.app.data.local.ChangeHistoryDao
import com.pulseroutines.app.data.local.ChangeHistoryEntity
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
import com.pulseroutines.app.engine.RoutineBackupCodec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoutineRepository(
    private val routineDao: RoutineDao,
    private val logDao: ExecutionLogDao,
    private val historyDao: ChangeHistoryDao
) {
    val routinesFlow: Flow<List<Routine>> =
        routineDao.observeAll().map { list -> list.map { it.toDomain() } }

    val logsFlow: Flow<List<ExecutionLogEntity>> = logDao.observeRecent()

    val changeHistoryFlow: Flow<List<ChangeHistoryEntity>> = historyDao.observeRecent()

    suspend fun getAllRoutinesOnce(): List<Routine> =
        routineDao.getAllOnce().map { it.toDomain() }

    suspend fun getRoutineById(id: Long): Routine? =
        routineDao.getById(id)?.toDomain()

    suspend fun saveRoutine(routine: Routine): Long {
        return if (routine.id == 0L) {
            val newId = routineDao.insert(RoutineEntity.fromDomain(routine))
            val saved = routine.copy(id = newId)
            historyDao.insert(
                ChangeHistoryEntity(
                    routineId = newId,
                    routineName = routine.name,
                    changeType = "CREATED",
                    summary = "Created ${if (routine.isMode) "mode" else "routine"} (${routine.conditions.size} IF, ${routine.actions.size} THEN)",
                    beforeSnapshotJson = "",
                    afterSnapshotJson = RoutineBackupCodec.encodeRoutine(saved),
                    timestampMillis = System.currentTimeMillis()
                )
            )
            newId
        } else {
            val before = routineDao.getById(routine.id)?.toDomain()
            routineDao.update(RoutineEntity.fromDomain(routine))
            historyDao.insert(
                ChangeHistoryEntity(
                    routineId = routine.id,
                    routineName = routine.name,
                    changeType = "EDITED",
                    summary = "Updated ${if (routine.isMode) "mode" else "routine"} (${routine.conditions.size} IF, ${routine.actions.size} THEN)",
                    beforeSnapshotJson = before?.let { RoutineBackupCodec.encodeRoutine(it) }.orEmpty(),
                    afterSnapshotJson = RoutineBackupCodec.encodeRoutine(routine),
                    timestampMillis = System.currentTimeMillis()
                )
            )
            routine.id
        }
    }

    suspend fun toggleRoutine(id: Long, enabled: Boolean) {
        val existing = routineDao.getById(id)?.toDomain() ?: return
        val updated = existing.copy(isEnabled = enabled)
        routineDao.update(RoutineEntity.fromDomain(updated))
        historyDao.insert(
            ChangeHistoryEntity(
                routineId = id,
                routineName = existing.name,
                changeType = "TOGGLED",
                summary = "Turned ${if (enabled) "ON" else "OFF"}",
                beforeSnapshotJson = RoutineBackupCodec.encodeRoutine(existing),
                afterSnapshotJson = RoutineBackupCodec.encodeRoutine(updated),
                timestampMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun markTriggered(id: Long, timestampMillis: Long = System.currentTimeMillis()) {
        routineDao.updateLastTriggered(id, timestampMillis)
    }

    suspend fun deleteRoutine(routine: Routine) {
        routineDao.delete(RoutineEntity.fromDomain(routine))
        historyDao.insert(
            ChangeHistoryEntity(
                routineId = routine.id,
                routineName = routine.name,
                changeType = "DELETED",
                summary = "Deleted ${if (routine.isMode) "mode" else "routine"}",
                beforeSnapshotJson = RoutineBackupCodec.encodeRoutine(routine),
                afterSnapshotJson = "",
                timestampMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun undoChange(entry: ChangeHistoryEntity): String {
        if (entry.isUndone) return "Already undone"
        return when (entry.changeType) {
            "CREATED" -> {
                routineDao.deleteById(entry.routineId)
                historyDao.markUndone(entry.id)
                "Undid creation of \"${entry.routineName}\""
            }
            "DELETED" -> {
                val restored = RoutineBackupCodec.decodeRoutine(entry.beforeSnapshotJson)
                    ?: return "Could not restore snapshot"
                routineDao.insert(RoutineEntity.fromDomain(restored))
                historyDao.markUndone(entry.id)
                "Restored \"${restored.name}\""
            }
            "EDITED", "TOGGLED" -> {
                val previous = RoutineBackupCodec.decodeRoutine(entry.beforeSnapshotJson)
                    ?: return "Could not restore previous version"
                routineDao.insert(RoutineEntity.fromDomain(previous))
                historyDao.markUndone(entry.id)
                "Reverted \"${previous.name}\""
            }
            else -> "Nothing to undo for this entry"
        }
    }

    suspend fun importRoutines(routines: List<Routine>, replaceExisting: Boolean): Int {
        if (replaceExisting) {
            routineDao.deleteAll()
        }
        routines.forEach { r ->
            routineDao.insert(RoutineEntity.fromDomain(r.copy(id = 0L)))
        }
        historyDao.insert(
            ChangeHistoryEntity(
                routineId = 0L,
                routineName = "Backup Import",
                changeType = "IMPORTED",
                summary = "Imported ${routines.size} item${if (routines.size == 1) "" else "s"}" +
                    if (replaceExisting) " (replaced existing)" else " (merged)",
                beforeSnapshotJson = "",
                afterSnapshotJson = "",
                timestampMillis = System.currentTimeMillis()
            )
        )
        return routines.size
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

    suspend fun clearLogs() = logDao.clearAll()

    suspend fun clearChangeHistory() = historyDao.clearAll()
}

object OptionalTemplates {
    fun all(): List<Routine> = listOf(
        Routine(
            name = "Shake for Flashlight",
            description = "Shake your phone gently → instantly toggles flashlight ON or OFF.",
            iconKey = "flash",
            isEnabled = false,
            conditionMatchMode = MatchMode.ALL,
            conditions = listOf(RoutineCondition(ConditionType.SHAKE_PHONE, intParam = 15, label = "Shake (Normal)")),
            actions = listOf(RoutineAction(ActionType.TOGGLE_FLASHLIGHT, intValue = 2, label = "Toggle flashlight"))
        ),
        Routine(
            name = "Flip Face Down Silent",
            description = "Flip phone screen-down → Vibrate mode + Do Not Disturb.",
            iconKey = "sleep",
            isMode = true,
            isEnabled = false,
            conditionMatchMode = MatchMode.ALL,
            conditions = listOf(RoutineCondition(ConditionType.FLIP_FACE_DOWN)),
            actions = listOf(
                RoutineAction(ActionType.SET_RINGER_MODE, intValue = 1, label = "Vibrate"),
                RoutineAction(ActionType.TOGGLE_DND, boolValue = true, label = "DND on")
            )
        ),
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
            description = "Secret SMS → live GPS to predefined + sender, lock screen, max volume, temp wallpaper, 2-min siren, 30s audio.",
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
                RoutineAction(ActionType.PLAY_SIREN, durationSeconds = 120, label = "Siren 2m"),
                RoutineAction(ActionType.RECORD_AUDIO, durationSeconds = 30, label = "Record 30s")
            )
        )
    )
}
