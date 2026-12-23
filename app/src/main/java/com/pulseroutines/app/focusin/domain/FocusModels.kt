package com.pulseroutines.app.focusin.domain

data class BlockRule(
    val id: Long = 0L,
    val name: String,
    val blockedPackages: Set<String>,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    /** ISO day values: 1 = Monday .. 7 = Sunday */
    val daysOfWeek: Set<Int>,
    val isEnabled: Boolean = true,
    val strictMode: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val isOvernight: Boolean
        get() = startMinuteOfDay > endMinuteOfDay

    val isFullDay: Boolean
        get() = startMinuteOfDay == endMinuteOfDay
}

data class FocusProtectionStatus(
    val hasUsageAccess: Boolean = false,
    val hasAccessibilityEnabled: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val hasDeviceAdmin: Boolean = false,
    val hasNotificationPermission: Boolean = false
) {
    val isCoreProtectionReady: Boolean
        get() = hasAccessibilityEnabled && hasDeviceAdmin

    val enabledCount: Int
        get() = listOf(
            hasAccessibilityEnabled,
            hasDeviceAdmin,
            hasUsageAccess,
            hasOverlayPermission,
            hasNotificationPermission
        ).count { it }
}

sealed interface RuleMutationResult {
    data class Success(val ruleId: Long) : RuleMutationResult
    data class Locked(
        val ruleName: String,
        val unlockAtMillis: Long,
        val remainingMillis: Long
    ) : RuleMutationResult
    data class Invalid(val message: String) : RuleMutationResult
}
