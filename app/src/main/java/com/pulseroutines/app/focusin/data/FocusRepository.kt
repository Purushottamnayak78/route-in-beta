package com.pulseroutines.app.focusin.data

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.pulseroutines.app.focusin.domain.BlockRule
import com.pulseroutines.app.focusin.domain.RuleMutationResult
import com.pulseroutines.app.focusin.domain.ScheduleTimeEvaluator
import com.pulseroutines.app.focusin.domain.TimeAnchor
import com.pulseroutines.app.focusin.domain.TimeTamperGuard
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FocusRepository(
    private val context: Context,
    private val ruleDao: BlockRuleDao,
    private val attemptDao: BlockAttemptDao,
    private val preferences: ShieldPreferences
) {
    val rulesFlow: Flow<List<BlockRule>> =
        ruleDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeBlockedCountToday(nowMillis: Long): Flow<Int> =
        attemptDao.observeCountSince(ScheduleTimeEvaluator.startOfTodayMillis(nowMillis))

    val recentAttemptsFlow: Flow<List<BlockAttemptEntity>> = attemptDao.observeRecent()

    suspend fun getAllRulesOnce(): List<BlockRule> =
        ruleDao.getAllOnce().map { it.toDomain() }

    suspend fun effectiveNowMillis(): Long = TimeTamperGuard.effectiveNowMillis(
        wallNowMillis = System.currentTimeMillis(),
        elapsedNowMillis = SystemClock.elapsedRealtime(),
        bootCount = readBootCount(),
        anchor = preferences.getAnchor()
    )

    suspend fun isClockTampered(): Boolean = TimeTamperGuard.isClockTampered(
        wallNowMillis = System.currentTimeMillis(),
        elapsedNowMillis = SystemClock.elapsedRealtime(),
        bootCount = readBootCount(),
        anchor = preferences.getAnchor()
    )

    suspend fun refreshTimeAnchor(rules: List<BlockRule>? = null) {
        val currentRules = rules ?: getAllRulesOnce()
        val now = effectiveNowMillis()
        val latestUnlock = ScheduleTimeEvaluator.getLatestActiveRunningUnlockMillis(currentRules, now)
        if (latestUnlock != null) {
            val existingAnchor = preferences.getAnchor()
            val bootCount = readBootCount()
            val wallNow = System.currentTimeMillis()
            val elapsedNow = SystemClock.elapsedRealtime()
            val shouldWrite = existingAnchor == null ||
                existingAnchor.lockedUntilWallMillis != latestUnlock ||
                existingAnchor.anchorBootCount != bootCount
            if (shouldWrite) {
                preferences.saveAnchor(
                    TimeAnchor(
                        anchorWallMillis = if (TimeTamperGuard.isClockTampered(wallNow, elapsedNow, bootCount, existingAnchor)) now else wallNow,
                        anchorElapsedMillis = elapsedNow,
                        anchorBootCount = bootCount,
                        lockedUntilWallMillis = latestUnlock
                    )
                )
            }
        } else {
            preferences.clearAnchor()
        }
    }

    suspend fun createRule(rule: BlockRule): RuleMutationResult {
        val validation = validateRule(rule)
        if (validation != null) return RuleMutationResult.Invalid(validation)
        val insertedId = ruleDao.insert(BlockRuleEntity.fromDomain(rule.copy(id = 0L)))
        refreshTimeAnchor()
        return RuleMutationResult.Success(insertedId)
    }

    suspend fun updateRule(rule: BlockRule): RuleMutationResult {
        val validation = validateRule(rule)
        if (validation != null) return RuleMutationResult.Invalid(validation)
        val existing = ruleDao.getById(rule.id)?.toDomain()
            ?: return RuleMutationResult.Invalid("Schedule not found.")
        val now = effectiveNowMillis()
        val activeWindow = ScheduleTimeEvaluator.getActiveWindow(existing, now)
        if (activeWindow != null) {
            return RuleMutationResult.Locked(existing.name, activeWindow.endMillis, activeWindow.remainingMillis(now))
        }
        ruleDao.update(
            BlockRuleEntity.fromDomain(
                rule.copy(
                    bypassUsedForWindowStart = existing.bypassUsedForWindowStart,
                    bypassUntilMillis = existing.bypassUntilMillis
                )
            )
        )
        refreshTimeAnchor()
        return RuleMutationResult.Success(rule.id)
    }

    suspend fun toggleRule(ruleId: Long, enabled: Boolean): RuleMutationResult {
        val existing = ruleDao.getById(ruleId)?.toDomain()
            ?: return RuleMutationResult.Invalid("Schedule not found.")
        val now = effectiveNowMillis()
        if (!enabled) {
            val activeWindow = ScheduleTimeEvaluator.getActiveWindow(existing, now)
            if (activeWindow != null) {
                return RuleMutationResult.Locked(existing.name, activeWindow.endMillis, activeWindow.remainingMillis(now))
            }
        }
        ruleDao.update(BlockRuleEntity.fromDomain(existing.copy(isEnabled = enabled)))
        refreshTimeAnchor()
        return RuleMutationResult.Success(existing.id)
    }

    suspend fun deleteRule(ruleId: Long): RuleMutationResult {
        val existing = ruleDao.getById(ruleId)?.toDomain()
            ?: return RuleMutationResult.Invalid("Schedule not found.")
        val now = effectiveNowMillis()
        val activeWindow = ScheduleTimeEvaluator.getActiveWindow(existing, now)
        if (activeWindow != null) {
            return RuleMutationResult.Locked(existing.name, activeWindow.endMillis, activeWindow.remainingMillis(now))
        }
        ruleDao.delete(BlockRuleEntity.fromDomain(existing))
        refreshTimeAnchor()
        return RuleMutationResult.Success(ruleId)
    }

    suspend fun activateFiveMinBypass(ruleId: Long): RuleMutationResult {
        val existing = ruleDao.getById(ruleId)?.toDomain()
            ?: return RuleMutationResult.Invalid("Schedule not found.")
        val now = effectiveNowMillis()
        val activeWindow = ScheduleTimeEvaluator.getActiveWindow(existing, now)
            ?: return RuleMutationResult.Invalid("This schedule is not running right now.")
        if (!existing.allowFiveMinBypass) {
            return RuleMutationResult.Invalid("5-min bypass is disabled for \"${existing.name}\".")
        }
        if (existing.hasUsedBypassForWindow(activeWindow.startMillis)) {
            return RuleMutationResult.Invalid("Your one-time 5-min pass for this window was already used.")
        }
        val until = minOf(now + ScheduleTimeEvaluator.FIVE_MIN_BYPASS_MILLIS, activeWindow.endMillis)
        ruleDao.updateBypass(existing.id, activeWindow.startMillis, until)
        logBlockedAttempt("focus-in.bypass", existing.name, "BYPASS_5M")
        return RuleMutationResult.Success(existing.id)
    }

    suspend fun hasAnyActiveStrictLock(): Boolean {
        val now = effectiveNowMillis()
        val rules = getAllRulesOnce()
        refreshTimeAnchor(rules)
        return ScheduleTimeEvaluator.hasAnyActiveStrictLock(rules, now)
    }

    suspend fun hasAnyRunningRule(): Boolean {
        val now = effectiveNowMillis()
        val rules = getAllRulesOnce()
        refreshTimeAnchor(rules)
        return ScheduleTimeEvaluator.hasAnyRunningRule(rules, now)
    }

    suspend fun logBlockedAttempt(packageName: String, ruleName: String, reason: String) {
        attemptDao.insert(
            BlockAttemptEntity(
                packageName = packageName,
                ruleName = ruleName,
                reason = reason,
                timestampMillis = System.currentTimeMillis()
            )
        )
    }

    private fun validateRule(rule: BlockRule): String? {
        if (rule.name.isBlank()) return "Enter a schedule name."
        if (rule.blockedPackages.isEmpty() && rule.blockedSystemFeatures.isEmpty()) {
            return "Pick at least one app or system feature to block."
        }
        if (rule.daysOfWeek.isEmpty()) return "Pick at least one day."
        if (rule.startMinuteOfDay !in 0..1439 || rule.endMinuteOfDay !in 0..1439) return "Invalid time range."
        return null
    }

    private fun readBootCount(): Int = runCatching {
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
    }.getOrDefault(-1)
}
