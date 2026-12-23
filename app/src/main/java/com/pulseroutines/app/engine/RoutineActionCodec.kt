package com.pulseroutines.app.engine

import com.pulseroutines.app.domain.model.ActionType
import com.pulseroutines.app.domain.model.ConditionJoiner
import com.pulseroutines.app.domain.model.ConditionType
import com.pulseroutines.app.domain.model.RoutineAction
import com.pulseroutines.app.domain.model.RoutineCondition
import java.util.Base64

/**
 * Backward-compatible Base64-safe codec for Multi-IF conditions (with per-condition AND/OR joiners)
 * and Multi-THEN actions. Automatically migrates legacy v3 enum names on decode.
 */
object RoutineActionCodec {

    private const val ITEM_SEP = ";"
    private const val FIELD_SEP = "|"
    private const val META_END_PREFIX = "__META_END__"

    data class DecodedActions(
        val actions: List<RoutineAction>,
        val endBehavior: com.pulseroutines.app.domain.model.EndBehavior =
            com.pulseroutines.app.domain.model.EndBehavior.KEEP_CHANGES,
        val followUpAction: RoutineAction? = null
    )

    fun encode(
        actions: List<RoutineAction>,
        endBehavior: com.pulseroutines.app.domain.model.EndBehavior =
            com.pulseroutines.app.domain.model.EndBehavior.KEEP_CHANGES,
        followUpAction: RoutineAction? = null
    ): String {
        val actionPart = actions.joinToString(ITEM_SEP) { encodeSingleAction(it) }
        val needsMeta = endBehavior != com.pulseroutines.app.domain.model.EndBehavior.KEEP_CHANGES ||
            followUpAction != null
        if (!needsMeta) return actionPart
        val followEncoded = followUpAction?.let { b64(encodeSingleAction(it)) }.orEmpty()
        val metaChunk = listOf(META_END_PREFIX, endBehavior.name, followEncoded).joinToString(FIELD_SEP)
        return if (actionPart.isEmpty()) metaChunk else "$actionPart$ITEM_SEP$metaChunk"
    }

    private fun encodeSingleAction(action: RoutineAction): String =
        listOf(
            action.type.name,
            action.durationSeconds.toString(),
            action.intValue.toString(),
            b64(action.textValue),
            b64(action.uriString),
            action.boolValue.toString(),
            b64(action.label)
        ).joinToString(FIELD_SEP)

    private fun decodeSingleAction(chunk: String): RoutineAction? {
        val parts = chunk.split(FIELD_SEP)
        if (parts.size < 7) return null
        val type = when (parts[0]) {
            "TOGGLE_WIFI_DATA" -> ActionType.TOGGLE_WIFI
            else -> runCatching { ActionType.valueOf(parts[0]) }.getOrNull()
        } ?: return null
        return RoutineAction(
            type = type,
            durationSeconds = parts[1].toIntOrNull() ?: 2,
            intValue = parts[2].toIntOrNull() ?: 100,
            textValue = unb64(parts[3]),
            uriString = unb64(parts[4]),
            boolValue = parts[5].toBooleanStrictOrNull() ?: true,
            label = unb64(parts[6])
        )
    }

    fun decodeWithMeta(raw: String): DecodedActions {
        if (raw.isBlank()) return DecodedActions(emptyList())
        val items = mutableListOf<RoutineAction>()
        var endBehavior = com.pulseroutines.app.domain.model.EndBehavior.KEEP_CHANGES
        var followUp: RoutineAction? = null
        raw.split(ITEM_SEP).forEach { chunk ->
            if (chunk.startsWith("$META_END_PREFIX$FIELD_SEP")) {
                val parts = chunk.split(FIELD_SEP)
                if (parts.size >= 2) {
                    endBehavior = runCatching {
                        com.pulseroutines.app.domain.model.EndBehavior.valueOf(parts[1])
                    }.getOrDefault(com.pulseroutines.app.domain.model.EndBehavior.KEEP_CHANGES)
                }
                if (parts.size >= 3 && parts[2].isNotBlank()) {
                    followUp = decodeSingleAction(unb64(parts[2]))
                }
            } else {
                decodeSingleAction(chunk)?.let { items.add(it) }
            }
        }
        return DecodedActions(items, endBehavior, followUp)
    }

    fun decode(raw: String): List<RoutineAction> = decodeWithMeta(raw).actions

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
                b64(cond.label),
                cond.joinWithPrev.name,
                cond.caseSensitive.toString()
            ).joinToString(FIELD_SEP)
        }

    fun decodeConditions(raw: String): List<RoutineCondition> {
        if (raw.isBlank()) return emptyList()
        return raw.split(ITEM_SEP).mapNotNull { chunk ->
            val parts = chunk.split(FIELD_SEP)
            if (parts.size < 11) return@mapNotNull null
            val type = resolveConditionTypeCompat(parts[0]) ?: return@mapNotNull null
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
            val joiner = if (parts.size >= 12) {
                runCatching { ConditionJoiner.valueOf(parts[11]) }.getOrDefault(ConditionJoiner.AND)
            } else {
                ConditionJoiner.AND
            }
            val caseSensitive = if (parts.size >= 13) {
                parts[12].toBooleanStrictOrNull() ?: false
            } else {
                // Preserve exact-case default for legacy SMS hashed-passphrase rules.
                type == ConditionType.SMS_KEYWORD && parts[8].isNotBlank()
            }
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
                label = unb64(parts[10]),
                joinWithPrev = joiner,
                caseSensitive = caseSensitive
            )
        }
    }

    private fun resolveConditionTypeCompat(name: String): ConditionType? {
        return when (name) {
            "BLUETOOTH_CONNECTED" -> ConditionType.BLUETOOTH_DEVICE
            "WIFI_CONNECTED" -> ConditionType.WIFI_NETWORK
            else -> runCatching { ConditionType.valueOf(name) }.getOrNull()
        }
    }

    private fun b64(value: String): String =
        Base64.getEncoder().encodeToString(value.toByteArray(Charsets.UTF_8))

    private fun unb64(value: String): String =
        if (value.isBlank()) ""
        else runCatching { String(Base64.getDecoder().decode(value), Charsets.UTF_8) }.getOrDefault("")
}
