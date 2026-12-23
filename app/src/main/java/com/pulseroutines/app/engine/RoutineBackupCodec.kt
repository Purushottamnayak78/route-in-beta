package com.pulseroutines.app.engine

import com.pulseroutines.app.domain.model.MatchMode
import com.pulseroutines.app.domain.model.Routine
import org.json.JSONArray
import org.json.JSONObject

/**
 * Portable JSON serializer used for BOTH single-routine Undo snapshots
 * and full local Export/Import backups (SAF, zero storage permissions needed).
 */
object RoutineBackupCodec {

    private const val FORMAT_VERSION = 1

    fun encodeRoutine(routine: Routine): String = routineToJson(routine).toString()

    fun decodeRoutine(json: String): Routine? {
        if (json.isBlank()) return null
        return runCatching { jsonToRoutine(JSONObject(json)) }.getOrNull()
    }

    fun exportBackup(
        routines: List<Routine>,
        themeModeName: String
    ): String {
        val root = JSONObject()
        root.put("app", "PulseRoutines")
        root.put("formatVersion", FORMAT_VERSION)
        root.put("exportedAtMillis", System.currentTimeMillis())
        root.put("themeMode", themeModeName)
        val arr = JSONArray()
        routines.forEach { arr.put(routineToJson(it)) }
        root.put("routines", arr)
        return root.toString(2)
    }

    data class ImportedBackup(
        val routines: List<Routine>,
        val themeModeName: String?
    )

    fun importBackup(rawJson: String): ImportedBackup? {
        return runCatching {
            val root = JSONObject(rawJson)
            if (root.optString("app") != "PulseRoutines" && !root.has("routines")) {
                return null
            }
            val arr = root.optJSONArray("routines") ?: return null
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(jsonToRoutine(obj).copy(id = 0L))
                }
            }
            ImportedBackup(
                routines = list,
                themeModeName = root.optString("themeMode").takeIf { it.isNotBlank() }
            )
        }.getOrNull()
    }

    private fun routineToJson(r: Routine): JSONObject = JSONObject().apply {
        put("id", r.id)
        put("name", r.name)
        put("description", r.description)
        put("isMode", r.isMode)
        put("iconKey", r.iconKey)
        put("isEnabled", r.isEnabled)
        put("conditionMatchMode", r.conditionMatchMode.name)
        put("conditionsEncoded", RoutineActionCodec.encodeConditions(r.conditions))
        put("actionsEncoded", RoutineActionCodec.encode(r.actions, r.endBehavior, r.followUpAction))
        put("cooldownSeconds", r.cooldownSeconds)
        put("lastTriggeredMillis", r.lastTriggeredMillis)
        put("createdAtMillis", r.createdAtMillis)
    }

    private fun jsonToRoutine(o: JSONObject): Routine {
        val decoded = RoutineActionCodec.decodeWithMeta(o.optString("actionsEncoded", ""))
        return Routine(
            id = o.optLong("id", 0L),
            name = o.optString("name", "Routine"),
            description = o.optString("description", ""),
            isMode = o.optBoolean("isMode", false),
            iconKey = o.optString("iconKey", "routine"),
            isEnabled = o.optBoolean("isEnabled", true),
            conditionMatchMode = runCatching {
                MatchMode.valueOf(o.optString("conditionMatchMode", MatchMode.ALL.name))
            }.getOrDefault(MatchMode.ALL),
            conditions = RoutineActionCodec.decodeConditions(o.optString("conditionsEncoded", "")),
            actions = decoded.actions,
            cooldownSeconds = o.optInt("cooldownSeconds", 30),
            lastTriggeredMillis = o.optLong("lastTriggeredMillis", 0L),
            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
            endBehavior = decoded.endBehavior,
            followUpAction = decoded.followUpAction
        )
    }
}
