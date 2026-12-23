package com.pulseroutines.app.engine

import android.content.Context
import com.pulseroutines.app.domain.model.ActionType
import com.pulseroutines.app.domain.model.ConditionJoiner
import com.pulseroutines.app.domain.model.ConditionType
import com.pulseroutines.app.domain.model.MatchMode
import com.pulseroutines.app.domain.model.Routine
import com.pulseroutines.app.domain.model.RoutineAction
import com.pulseroutines.app.domain.model.RoutineCondition
import com.pulseroutines.app.focusin.domain.BlockRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class DiscoveryRoutineTemplate(
    val id: String,
    val name: String,
    val description: String,
    val category: String,
    val routine: Routine
)

data class DiscoveryFocusTemplate(
    val id: String,
    val name: String,
    val description: String,
    val category: String,
    val rule: BlockRule
)

data class DiscoveryCatalog(
    val catalogVersion: Int,
    val updatedAt: String,
    val routines: List<DiscoveryRoutineTemplate>,
    val focusSchedules: List<DiscoveryFocusTemplate>,
    val isFromLiveGitHub: Boolean
)

object DiscoveryCatalogRepository {

    const val STUDIO_API_URL =
        "https://route-in-studio-740541695553.asia-southeast1.run.app/api/catalog"
    const val CATALOG_RAW_URL =
        "https://raw.githubusercontent.com/purushotthamnayak1-ui/PulseRoutines/main/discovery/catalog.json"

    suspend fun fetchLiveOrFallback(context: Context): DiscoveryCatalog = withContext(Dispatchers.IO) {
        val cacheFile = java.io.File(context.filesDir, "discovery_cache.json")
        for (endpoint in listOf(STUDIO_API_URL, CATALOG_RAW_URL)) {
            val live = runCatching {
                val conn = (URL("$endpoint?t=${System.currentTimeMillis()}").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    useCaches = false
                    setRequestProperty("User-Agent", "Route-in-Discovery")
                }
                try {
                    if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
                    val raw = conn.inputStream.bufferedReader().use { it.readText() }
                    val parsed = parseCatalog(raw, isFromLive = true)
                    runCatching { cacheFile.writeText(raw) }
                    parsed
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
            if (live != null) return@withContext live
        }

        val cachedRaw = runCatching { if (cacheFile.exists()) cacheFile.readText() else null }.getOrNull()
        if (!cachedRaw.isNullOrBlank()) {
            runCatching { parseCatalog(cachedRaw, isFromLive = true) }.getOrNull()?.let { return@withContext it }
        }

        val bundledRaw = runCatching {
            context.assets.open("discovery_catalog.json").bufferedReader().use { it.readText() }
        }.getOrNull()

        val parsedBundled = if (!bundledRaw.isNullOrBlank()) {
            runCatching { parseCatalog(bundledRaw, isFromLive = false) }.getOrNull()
        } else null
        return@withContext parsedBundled ?: DiscoveryCatalog(0, "", emptyList(), emptyList(), isFromLiveGitHub = false)
    }

    fun parseCatalog(rawJson: String, isFromLive: Boolean): DiscoveryCatalog {
        val root = JSONObject(rawJson)
        val version = root.optInt("catalogVersion", 1)
        val updatedAt = root.optString("updatedAt", "")

        val routineTemplates = mutableListOf<DiscoveryRoutineTemplate>()
        val rArr = root.optJSONArray("routines")
        if (rArr != null) {
            for (i in 0 until rArr.length()) {
                val obj = rArr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "r-$i")
                val name = obj.optString("name", "").trim()
                if (name.isEmpty()) continue
                val desc = obj.optString("description", "")
                val category = obj.optString("category", "Everyday")
                val matchMode = runCatching { MatchMode.valueOf(obj.optString("matchMode", "ALL")) }
                    .getOrDefault(MatchMode.ALL)

                val conditions = mutableListOf<RoutineCondition>()
                val cArr = obj.optJSONArray("conditions")
                if (cArr != null) {
                    for (j in 0 until cArr.length()) {
                        val c = cArr.optJSONObject(j) ?: continue
                        val cType = runCatching { ConditionType.valueOf(c.optString("type", "")) }.getOrNull() ?: continue
                        val joiner = runCatching { ConditionJoiner.valueOf(c.optString("joiner", "AND")) }
                            .getOrDefault(ConditionJoiner.AND)
                        val senders = mutableSetOf<String>()
                        c.optJSONArray("trustedSenders")?.let { arr ->
                            for (k in 0 until arr.length()) {
                                val s = arr.optString(k).trim()
                                if (s.isNotEmpty()) senders.add(s)
                            }
                        }
                        if (senders.isEmpty()) {
                            val csv = c.optString("trustedSendersText", "").trim()
                            if (csv.isNotEmpty()) {
                                csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { senders.add(it) }
                            }
                        }
                        conditions.add(
                            RoutineCondition(
                                type = cType,
                                textParam = c.optString("valueText", c.optString("textParam", "")),
                                intParam = if (c.has("intParam")) c.optInt("intParam", 0) else c.optInt("intValue", 0),
                                boolParam = if (c.has("boolParam")) c.optBoolean("boolParam", true) else c.optBoolean("boolValue", true),
                                trustedSenders = senders,
                                joinWithPrev = joiner,
                                caseSensitive = c.optBoolean("caseSensitive", false)
                            )
                        )
                    }
                }

                val actions = mutableListOf<RoutineAction>()
                val aArr = obj.optJSONArray("actions")
                if (aArr != null) {
                    for (j in 0 until aArr.length()) {
                        val a = aArr.optJSONObject(j) ?: continue
                        val aType = runCatching { ActionType.valueOf(a.optString("type", "")) }.getOrNull() ?: continue
                        actions.add(
                            RoutineAction(
                                type = aType,
                                durationSeconds = a.optInt("durationSeconds", 0),
                                intValue = a.optInt("intValue", 100),
                                textValue = a.optString("textValue", ""),
                                boolValue = a.optBoolean("boolValue", true)
                            )
                        )
                    }
                }

                val endBehavior = runCatching {
                    com.pulseroutines.app.domain.model.EndBehavior.valueOf(obj.optString("endBehavior", "KEEP_CHANGES"))
                }.getOrDefault(com.pulseroutines.app.domain.model.EndBehavior.KEEP_CHANGES)
                val followUpObj = obj.optJSONObject("followUpAction")
                val followUpAction = followUpObj?.let { fa ->
                    val fType = runCatching { ActionType.valueOf(fa.optString("type", "")) }.getOrNull()
                    if (fType != null) {
                        RoutineAction(
                            type = fType,
                            durationSeconds = fa.optInt("durationSeconds", 0),
                            intValue = fa.optInt("intValue", 100),
                            textValue = fa.optString("textValue", ""),
                            boolValue = fa.optBoolean("boolValue", true)
                        )
                    } else null
                }

                routineTemplates.add(
                    DiscoveryRoutineTemplate(
                        id = id,
                        name = name,
                        description = desc,
                        category = category,
                        routine = Routine(
                            id = 0L,
                            name = name,
                            description = desc,
                            isMode = obj.optBoolean("isMode", false),
                            iconKey = obj.optString("iconKey", "routine"),
                            isEnabled = true,
                            conditionMatchMode = matchMode,
                            conditions = conditions,
                            actions = actions,
                            endBehavior = endBehavior,
                            followUpAction = followUpAction
                        )
                    )
                )
            }
        }

        val focusTemplates = mutableListOf<DiscoveryFocusTemplate>()
        val fArr = root.optJSONArray("focusSchedules")
        if (fArr != null) {
            for (i in 0 until fArr.length()) {
                val obj = fArr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "f-$i")
                val name = obj.optString("name", "").trim()
                if (name.isEmpty()) continue
                val desc = obj.optString("description", "")
                val category = obj.optString("category", "Focus")

                val pkgs = mutableSetOf<String>()
                obj.optJSONArray("blockedPackages")?.let { arr ->
                    for (j in 0 until arr.length()) {
                        val p = arr.optString(j).trim()
                        if (p.isNotEmpty()) pkgs.add(p)
                    }
                }
                val days = mutableSetOf<Int>()
                obj.optJSONArray("daysOfWeek")?.let { arr ->
                    for (j in 0 until arr.length()) {
                        val d = arr.optInt(j, -1)
                        if (d in 1..7) days.add(d)
                    }
                }
                val sysFeatures = mutableSetOf<String>()
                obj.optJSONArray("blockedSystemFeatures")?.let { arr ->
                    for (j in 0 until arr.length()) {
                        val s = arr.optString(j).trim()
                        if (s.isNotEmpty()) sysFeatures.add(s)
                    }
                }

                focusTemplates.add(
                    DiscoveryFocusTemplate(
                        id = id,
                        name = name,
                        description = desc,
                        category = category,
                        rule = BlockRule(
                            id = 0L,
                            name = name,
                            blockedPackages = pkgs,
                            startMinuteOfDay = obj.optInt("startMinuteOfDay", 19 * 60).coerceIn(0, 1439),
                            endMinuteOfDay = obj.optInt("endMinuteOfDay", 7 * 60).coerceIn(0, 1439),
                            daysOfWeek = if (days.isEmpty()) setOf(1, 2, 3, 4, 5, 6, 7) else days,
                            isEnabled = true,
                            strictMode = obj.optBoolean("strictMode", true),
                            allowFiveMinBypass = obj.optBoolean("allowFiveMinBypass", false),
                            blockedSystemFeatures = sysFeatures
                        )
                    )
                )
            }
        }

        return DiscoveryCatalog(
            catalogVersion = version,
            updatedAt = updatedAt,
            routines = routineTemplates,
            focusSchedules = focusTemplates,
            isFromLiveGitHub = isFromLive
        )
    }
}
