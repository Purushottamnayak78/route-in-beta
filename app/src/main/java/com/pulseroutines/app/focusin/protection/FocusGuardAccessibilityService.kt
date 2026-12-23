package com.pulseroutines.app.focusin.protection

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.pulseroutines.app.BlockedActivity
import com.pulseroutines.app.PulseRoutinesApp
import com.pulseroutines.app.R
import com.pulseroutines.app.focusin.domain.BlockRule
import com.pulseroutines.app.focusin.domain.ScheduleTimeEvaluator
import com.pulseroutines.app.focusin.domain.TimeAnchor
import com.pulseroutines.app.focusin.domain.TimeTamperGuard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class FocusGuardAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile private var cachedRules: List<BlockRule> = emptyList()
    @Volatile private var cachedAnchor: TimeAnchor? = null
    @Volatile private var lastLaunchElapsedMs: Long = 0L
    @Volatile private var lastLoggedKey: String = ""
    @Volatile private var lastLoggedElapsedMs: Long = 0L

    private val ignoredPackages = setOf(
        "com.android.systemui",
        "com.google.android.inputmethod.latin",
        "com.samsung.android.honeyboard",
        "com.android.inputmethod.latin",
        "com.google.android.apps.nexuslauncher",
        "com.sec.android.app.launcher",
        "com.miui.home",
        "com.android.launcher",
        "com.android.launcher3"
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        val app = applicationContext as PulseRoutinesApp

        serviceScope.launch {
            app.focusRepository.rulesFlow.collectLatest { rules ->
                cachedRules = rules
                app.focusRepository.refreshTimeAnchor(rules)
                if (ScheduleTimeEvaluator.hasAnyActiveStrictLock(rules, effectiveNow())) {
                    FocusMonitorService.start(this@FocusGuardAccessibilityService)
                }
            }
        }
        serviceScope.launch {
            app.shieldPreferences.anchorFlow.collectLatest { anchor -> cachedAnchor = anchor }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val pkgName = event.packageName?.toString() ?: return
        if (pkgName.isBlank() || pkgName == packageName || pkgName in ignoredPackages) return

        val rules = cachedRules
        if (rules.isEmpty()) return
        val now = effectiveNow()

        // 1. Direct app block enforcement
        val activeWindow = ScheduleTimeEvaluator
            .getActiveWindowsForPackage(rules, pkgName, now)
            .firstOrNull()

        if (activeWindow != null) {
            triggerBlock(
                blockedPackage = pkgName,
                ruleName = activeWindow.rule.name,
                windowStartMillis = activeWindow.startMillis,
                windowEndMillis = activeWindow.endMillis,
                isTamper = false,
                tamperReason = null
            )
            return
        }

        // 2. Anti-bypass & anti-uninstall guard while any strict lock rule is active
        val latestStrictUnlock = ScheduleTimeEvaluator.getLatestActiveStrictUnlockMillis(rules, now) ?: return
        if (!isPotentiallySensitivePackage(pkgName)) return

        val className = event.className?.toString().orEmpty()
        val visibleTexts = collectVisibleTexts(rootInActiveWindow, event)
        val reason = TamperMatcher.evaluate(
            packageName = pkgName,
            className = className,
            visibleTexts = visibleTexts,
            appLabel = getString(R.string.app_name),
            hasActiveStrictLock = true
        ) ?: return

        val earliestStart = rules
            .mapNotNull { ScheduleTimeEvaluator.getStrictLockWindow(it, now)?.startMillis }
            .minOrNull() ?: now

        triggerBlock(
            blockedPackage = pkgName,
            ruleName = reason.title,
            windowStartMillis = earliestStart,
            windowEndMillis = latestStrictUnlock,
            isTamper = true,
            tamperReason = reason
        )
    }

    private fun triggerBlock(
        blockedPackage: String,
        ruleName: String,
        windowStartMillis: Long,
        windowEndMillis: Long,
        isTamper: Boolean,
        tamperReason: TamperBlockReason?
    ) {
        val elapsed = SystemClock.elapsedRealtime()
        if (elapsed - lastLaunchElapsedMs < 650L) return
        lastLaunchElapsedMs = elapsed

        performGlobalAction(GLOBAL_ACTION_HOME)

        val app = applicationContext as PulseRoutinesApp
        val displayTitle = if (isTamper && tamperReason != null) tamperReason.title
        else app.focusUsageHelper.resolveAppLabel(blockedPackage)

        val logKey = "$blockedPackage:$ruleName"
        if (logKey != lastLoggedKey || elapsed - lastLoggedElapsedMs > 3_500L) {
            lastLoggedKey = logKey
            lastLoggedElapsedMs = elapsed
            serviceScope.launch {
                app.focusRepository.logBlockedAttempt(
                    packageName = blockedPackage,
                    ruleName = ruleName,
                    reason = if (isTamper) tamperReason?.name ?: "TAMPER" else "APP_BLOCK"
                )
            }
        }

        startActivity(
            BlockedActivity.createIntent(
                context = this,
                displayTitle = displayTitle,
                ruleName = ruleName,
                windowStartMillis = windowStartMillis,
                windowEndMillis = windowEndMillis,
                isTamper = isTamper,
                tamperMessage = tamperReason?.message
            )
        )
    }

    private fun isPotentiallySensitivePackage(pkgName: String): Boolean {
        val lower = pkgName.lowercase()
        return lower.contains("settings") ||
            lower.contains("packageinstaller") ||
            lower.contains("securitycenter") ||
            lower.contains("safecenter") ||
            lower.contains("systemmanager") ||
            lower.contains("permissionmanager") ||
            lower.contains("security") ||
            lower == "com.android.vending"
    }

    private fun collectVisibleTexts(root: AccessibilityNodeInfo?, event: AccessibilityEvent): List<String> {
        val result = ArrayList<String>(48)
        event.text?.forEach { cs -> if (!cs.isNullOrBlank()) result.add(cs.toString()) }
        event.contentDescription?.takeIf { it.isNotBlank() }?.let { result.add(it.toString()) }
        root ?: return result
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < 45 && result.size < 60) {
            val node = queue.removeFirst()
            visited++
            node.text?.takeIf { it.isNotBlank() }?.let { result.add(it.toString()) }
            node.contentDescription?.takeIf { it.isNotBlank() }?.let { result.add(it.toString()) }
            for (i in 0 until node.childCount) {
                if (queue.size > 45) break
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return result
    }

    private fun effectiveNow(): Long {
        val bootCount = runCatching {
            Settings.Global.getInt(contentResolver, Settings.Global.BOOT_COUNT, -1)
        }.getOrDefault(-1)
        return TimeTamperGuard.effectiveNowMillis(
            wallNowMillis = System.currentTimeMillis(),
            elapsedNowMillis = SystemClock.elapsedRealtime(),
            bootCount = bootCount,
            anchor = cachedAnchor
        )
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
