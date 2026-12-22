package com.pulseroutines.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.pulseroutines.app.domain.model.Routine
import com.pulseroutines.app.domain.model.TriggerType
import com.pulseroutines.app.engine.RoutineActionCodec

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val description: String,
    val iconKey: String,
    val isEnabled: Boolean,
    val triggerType: String,
    val triggerParam: String,
    val triggerSecretSalt: String,
    val triggerSecretHash: String,
    val trustedSenders: Set<String>,
    val cooldownSeconds: Int,
    val actionsSerialized: String,
    val lastTriggeredMillis: Long,
    val createdAtMillis: Long
) {
    fun toDomain(): Routine = Routine(
        id = id,
        name = name,
        description = description,
        iconKey = iconKey,
        isEnabled = isEnabled,
        triggerType = runCatching { TriggerType.valueOf(triggerType) }
            .getOrDefault(TriggerType.MANUAL),
        triggerParam = triggerParam,
        triggerSecretSalt = triggerSecretSalt,
        triggerSecretHash = triggerSecretHash,
        trustedSenders = trustedSenders,
        cooldownSeconds = cooldownSeconds,
        actions = RoutineActionCodec.decode(actionsSerialized),
        lastTriggeredMillis = lastTriggeredMillis,
        createdAtMillis = createdAtMillis
    )

    companion object {
        fun fromDomain(routine: Routine): RoutineEntity = RoutineEntity(
            id = routine.id,
            name = routine.name,
            description = routine.description,
            iconKey = routine.iconKey,
            isEnabled = routine.isEnabled,
            triggerType = routine.triggerType.name,
            triggerParam = routine.triggerParam,
            triggerSecretSalt = routine.triggerSecretSalt,
            triggerSecretHash = routine.triggerSecretHash,
            trustedSenders = routine.trustedSenders,
            cooldownSeconds = routine.cooldownSeconds,
            actionsSerialized = RoutineActionCodec.encode(routine.actions),
            lastTriggeredMillis = routine.lastTriggeredMillis,
            createdAtMillis = routine.createdAtMillis
        )
    }
}
