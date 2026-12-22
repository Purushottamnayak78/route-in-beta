package com.pulseroutines.app.engine

import com.pulseroutines.app.domain.model.ActionType
import com.pulseroutines.app.domain.model.RoutineAction
import java.util.Base64

/**
 * Pure Kotlin deterministic serializer for [RoutineAction] lists stored in Room.
 * Uses Base64 field encoding so arbitrary filenames, URIs, and messages never collide.
 */
object RoutineActionCodec {

    private const val ACTION_SEP = ";"
    private const val FIELD_SEP = "|"

    fun encode(actions: List<RoutineAction>): String {
        return actions.joinToString(ACTION_SEP) { action ->
            listOf(
                action.type.name,
                action.durationSeconds.toString(),
                b64(action.textValue),
                b64(action.uriString),
                action.boolValue.toString(),
                b64(action.label)
            ).joinToString(FIELD_SEP)
        }
    }

    fun decode(raw: String): List<RoutineAction> {
        if (raw.isBlank()) return emptyList()
        return raw.split(ACTION_SEP).mapNotNull { chunk ->
            val parts = chunk.split(FIELD_SEP)
            if (parts.size < 6) return@mapNotNull null
            val type = runCatching { ActionType.valueOf(parts[0]) }.getOrNull() ?: return@mapNotNull null
            RoutineAction(
                type = type,
                durationSeconds = parts[1].toIntOrNull() ?: 2,
                textValue = unb64(parts[2]),
                uriString = unb64(parts[3]),
                boolValue = parts[4].toBooleanStrictOrNull() ?: true,
                label = unb64(parts[5])
            )
        }
    }

    private fun b64(value: String): String =
        Base64.getEncoder().encodeToString(value.toByteArray(Charsets.UTF_8))

    private fun unb64(value: String): String =
        if (value.isBlank()) ""
        else runCatching { String(Base64.getDecoder().decode(value), Charsets.UTF_8) }.getOrDefault("")
}
