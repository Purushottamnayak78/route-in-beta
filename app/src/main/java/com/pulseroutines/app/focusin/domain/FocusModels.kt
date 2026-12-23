package com.pulseroutines.app.focusin.domain

enum class SystemBlockFeature(
    val key: String,
    val label: String,
    val description: String
) {
    PACKAGE_INSTALLER(
        key = "PACKAGE_INSTALLER",
        label = "App installer & uninstalls",
        description = "Blocks Package Installer so apps cannot be installed or uninstalled"
    ),
    DEVICE_ADMIN_SETTINGS(
        key = "DEVICE_ADMIN_SETTINGS",
        label = "Device Admin settings",
        description = "Prevents turning off Device Admin or uninstall guard"
    ),
    ACCESSIBILITY_SETTINGS(
        key = "ACCESSIBILITY_SETTINGS",
        label = "Accessibility settings",
        description = "Locks Accessibility page so Focus-in shield cannot be disabled"
    ),
    USAGE_ACCESS_SETTINGS(
        key = "USAGE_ACCESS_SETTINGS",
        label = "Usage access settings",
        description = "Prevents revoking Usage Access during schedule"
    ),
    APP_INFO_SETTINGS(
        key = "APP_INFO_SETTINGS",
        label = "App Info & force stop",
        description = "Blocks Force Stop, Clear Data, and Uninstall in App Info"
    ),
    DATE_TIME_SETTINGS(
        key = "DATE_TIME_SETTINGS",
        label = "Date & time settings",
        description = "Blocks changing phone clock or timezone"
    ),
    DEVELOPER_OPTIONS(
        key = "DEVELOPER_OPTIONS",
        label = "Developer options",
        description = "Blocks Developer Options & USB debugging changes"
    ),
    PLAY_STORE(
        key = "PLAY_STORE",
        label = "Play Store",
        description = "Blocks Play Store to prevent installing or uninstalling apps"
    ),
    GENERAL_SETTINGS(
        key = "GENERAL_SETTINGS",
        label = "All System Settings",
        description = "Locks the entire Settings app during this scheduled window"
    );

    companion object {
        val defaultStrictSet: Set<String> = setOf(
            PACKAGE_INSTALLER.key,
            DEVICE_ADMIN_SETTINGS.key,
            ACCESSIBILITY_SETTINGS.key,
            USAGE_ACCESS_SETTINGS.key,
            APP_INFO_SETTINGS.key,
            DATE_TIME_SETTINGS.key
        )

        fun fromKey(key: String): SystemBlockFeature? = entries.firstOrNull { it.key == key }
    }
}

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
    val allowFiveMinBypass: Boolean = false,
    val bypassUsedForWindowStart: Long = 0L,
    val bypassUntilMillis: Long = 0L,
    val blockedSystemFeatures: Set<String> = emptySet(),
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val isOvernight: Boolean
        get() = startMinuteOfDay > endMinuteOfDay

    val isFullDay: Boolean
        get() = startMinuteOfDay == endMinuteOfDay

    fun isBypassActiveForWindow(windowStartMillis: Long, nowMillis: Long): Boolean =
        allowFiveMinBypass &&
            bypassUsedForWindowStart == windowStartMillis &&
            nowMillis < bypassUntilMillis

    fun hasUsedBypassForWindow(windowStartMillis: Long): Boolean =
        bypassUsedForWindowStart == windowStartMillis && bypassUsedForWindowStart > 0L

    fun canUseBypassForWindow(windowStartMillis: Long, nowMillis: Long): Boolean =
        allowFiveMinBypass &&
            !hasUsedBypassForWindow(windowStartMillis) &&
            nowMillis >= windowStartMillis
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
