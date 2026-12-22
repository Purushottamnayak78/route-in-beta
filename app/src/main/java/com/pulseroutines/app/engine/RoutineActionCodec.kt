package com.pulseroutines.app.engine

import com.pulseroutines.app.domain.model.ActionType
import com.pulseroutines.app.domain.model.ConditionType
import com.pulseroutines.app.domain.model.RoutineAction
import com.pulseroutines.app.domain.model.RoutineCondition
import java.util.Base64

/**
 * Pure Kotlin Base64-safe codecs serializing ordered Multi-IF conditions and
 * Multi-THEN actions for local Room storage with zero delimiter collisions.
 */
object RoutineActionCodec {

    private const val ITEM_SEP = ";"
    private const val FIELD_SEP = "|"

    fun encode(actions: List<RoutineAction>): String =
        actions.joinToString(ITEM_SEP) { action ->
            listOf(
                action.type.name,
                action.durationSeconds.toString(),
                action.intValue.toString(),
                b64(action.textValue),
                b64(action.uriString),
                action.boolValue.toString(),
                b64(action.label)
            ).joinToString(FIELD_SEP)
        }

    fun decode(raw: String): List<RoutineAction> {
        if (raw.isBlank()) return emptyList()
        return raw.split(ITEM_SEP).mapNotNull { chunk ->
            val parts = chunk.split(FIELD_SEP)
            if (parts.size < 7) return@mapNotNull null
            val type = runCatching { ActionType.valueOf(parts[0]) }.getOrNull() ?: return@mapNotNull null
            RoutineAction(
                type = type,
                durationSeconds = parts[1].toIntOrNull() ?: 2,
                intValue = parts[2].toIntOrNull() ?: 100,
                textValue = unb64(parts[3]),
                uriString = unb64(parts[4]),
                boolValue = parts[5].toBooleanStrictOrNull() ?: true,
                label = unb64(parts[6])
            )
        }
    }

    fun encodeConditions(conditions: List<RoutineCondition>): String =
        conditions.joinToString(ITEM_SEP) { cond ->
            listOf(
                cond.type.name,
                b64(cond.textParam),
                cond.intParam.toString(),
                cond.startMinute.toString(),
                cond.endMinute.toString(),
                cond.daysOfWeek.sorted().joinToString(","),
                cond.boolParam.toString(),
                cond.secretSalt,
                cond.secretHash,
                b64(cond.trustedSenders.joinToString(",")),
                b64(cond.label)
            ).joinToString(FIELD_SEP)
        }

    fun decodeConditions(raw: String): List<RoutineCondition> {
        if (raw.isBlank()) return emptyList()
        return raw.split(ITEM_SEP).mapNotNull { chunk ->
            val parts = chunk.split(FIELD_SEP)
            if (parts.size < 11) return@mapNotNull null
            val type = runCatching { ConditionType.valueOf(parts[0]) }.getOrNull() ?: return@mapNotNull null
            val days = parts[5]
                .split(",")
                .mapNotNull { it.toIntOrNull() }
                .filter { it in 1..7 }
                .toSet()
                .ifEmpty { setOf(1, 2, 3, 4, 5, 6, 7) }
            val senders = unb64(parts[9])
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
            RoutineCondition(
                type = type,
                textParam = unb64(parts[1]),
                intParam = parts[2].toIntOrNull() ?: 0,
                startMinute = parts[3].toIntOrNull() ?: (19 * 60),
                endMinute = parts[4].toIntOrNull() ?: (7 * 60),
                daysOfWeek = days,
                boolParam = parts[6].toBooleanStrictOrNull() ?: true,
                secretSalt = parts[7],
                secretHash = parts[8],
                trustedSenders = senders,
                label = unb64(parts[10])
            )
        }
    }

    private fun b64(value: String): String =
        Base64.getEncoder().encodeToString(value.toByteArray(Charsets.UTF_8))

    private fun unb64(value: String): String =
        if (value.isBlank()) ""
        else runCatching { String(Base64.getDecoder().decode(value), Charsets.UTF_8) }.getOrDefault("")
}
