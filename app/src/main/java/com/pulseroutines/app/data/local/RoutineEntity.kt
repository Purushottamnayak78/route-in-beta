package com.pulseroutines.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.pulseroutines.app.domain.model.MatchMode
import com.pulseroutines.app.domain.model.Routine
import com.pulseroutines.app.engine.RoutineActionCodec

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val description: String,
    val isMode: Boolean,
    val iconKey: String,
    val isEnabled: Boolean,
    val conditionMatchMode: String,
    val conditionsSerialized: String,
    val actionsSerialized: String,
    val cooldownSeconds: Int,
    val lastTriggeredMillis: Long,
    val createdAtMillis: Long
) {
    fun toDomain(): Routine = Routine(
        id = id,
        name = name,
        description = description,
        isMode = isMode,
        iconKey = iconKey,
        isEnabled = isEnabled,
        conditionMatchMode = runCatching { MatchMode.valueOf(conditionMatchMode) }
            .getOrDefault(MatchMode.ALL),
        conditions = RoutineActionCodec.decodeConditions(conditionsSerialized),
        actions = RoutineActionCodec.decode(actionsSerialized),
        cooldownSeconds = cooldownSeconds,
        lastTriggeredMillis = lastTriggeredMillis,
        createdAtMillis = createdAtMillis
    )

    companion object {
        fun fromDomain(routine: Routine): RoutineEntity = RoutineEntity(
            id = routine.id,
            name = routine.name,
            description = routine.description,
            isMode = routine.isMode,
            iconKey = routine.iconKey,
            isEnabled = routine.isEnabled,
            conditionMatchMode = routine.conditionMatchMode.name,
            conditionsSerialized = RoutineActionCodec.encodeConditions(routine.conditions),
            actionsSerialized = RoutineActionCodec.encode(routine.actions),
            cooldownSeconds = routine.cooldownSeconds,
            lastTriggeredMillis = routine.lastTriggeredMillis,
            createdAtMillis = routine.createdAtMillis
        )
    }
}
