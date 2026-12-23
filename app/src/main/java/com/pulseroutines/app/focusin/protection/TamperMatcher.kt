package com.pulseroutines.app.focusin.protection

import com.pulseroutines.app.focusin.domain.SystemBlockFeature

enum class TamperBlockReason(val title: String, val message: String) {
    UNINSTALL_ATTEMPT(
        title = "Uninstall Protected",
        message = "Route-in (Focus-in) cannot be uninstalled while a block schedule is active."
    ),
    PACKAGE_INSTALLER_BLOCKED(
        title = "App Installer Blocked",
        message = "Installing or uninstalling apps is blocked by your active Focus-in schedule."
    ),
    PLAY_STORE_BLOCKED(
        title = "Play Store Blocked",
        message = "Play Store is blocked during your active Focus-in schedule."
    ),
    DEVICE_ADMIN_SETTINGS(
        title = "Admin Guard Locked",
        message = "Device Admin settings cannot be opened or disabled during an active Focus-in schedule."
    ),
    ACCESSIBILITY_SETTINGS(
        title = "Shield Service Locked",
        message = "Focus-in Accessibility settings are locked until your active schedule finishes."
    ),
    APP_INFO_SETTINGS(
        title = "App Settings Locked",
        message = "Force stop, clear data, and uninstall options are locked during your active window."
    ),
    DATE_TIME_SETTINGS(
        title = "Clock Settings Locked",
        message = "Changing date or time is blocked while a Focus-in window is active."
    ),
    USAGE_ACCESS_SETTINGS(
        title = "Usage Access Locked",
        message = "Usage access cannot be revoked while a block schedule is running."
    ),
    DEVELOPER_OPTIONS_BLOCKED(
        title = "Developer Options Locked",
        message = "Developer Options are blocked during your active Focus-in schedule."
    ),
    GENERAL_SETTINGS_BLOCKED(
        title = "System Settings Locked",
        message = "System Settings is blocked by your active Focus-in schedule."
    )
}

object TamperMatcher {

    private val settingsPackages = setOf(
        "com.android.settings",
        "com.samsung.android.settings",
        "com.miui.securitycenter",
        "com.coloros.safecenter",
        "com.oplus.safecenter",
        "com.huawei.systemmanager",
        "com.vivo.permissionmanager",
        "com.oneplus.security"
    )

    private val packageInstallerPackages = setOf(
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.samsung.android.packageinstaller",
        "com.miui.packageinstaller"
    )

    private const val PLAY_STORE_PACKAGE = "com.android.vending"

    fun evaluate(
        packageName: String,
        className: String,
        visibleTexts: Collection<String>,
        appLabel: String,
        hasActiveStrictLock: Boolean,
        blockedSystemFeatures: Set<String> = emptySet()
    ): TamperBlockReason? {
        if (!hasActiveStrictLock && blockedSystemFeatures.isEmpty()) return null

        val features = if (hasActiveStrictLock) {
            blockedSystemFeatures + SystemBlockFeature.defaultStrictSet
        } else {
            blockedSystemFeatures
        }

        val lowerPkg = packageName.lowercase()
        val lowerClass = className.lowercase()
        val lowerLabel = appLabel.lowercase()
        val joinedText = visibleTexts.joinToString(" | ").lowercase()
        val mentionsOurApp = joinedText.contains(lowerLabel) ||
            joinedText.contains("route-in") ||
            joinedText.contains("focus-in") ||
            joinedText.contains("com.pulseroutines.app") ||
            joinedText.contains("pulseroutines")

        // 1. Package Installer (either uninstall of Route-in OR full installer block when selected)
        if (lowerPkg in packageInstallerPackages || lowerPkg.contains("packageinstaller")) {
            if (mentionsOurApp && (
                    joinedText.contains("uninstall") ||
                        joinedText.contains("delete") ||
                        joinedText.contains("remove")
                    )
            ) {
                return TamperBlockReason.UNINSTALL_ATTEMPT
            }
            if (SystemBlockFeature.PACKAGE_INSTALLER.key in blockedSystemFeatures) {
                return TamperBlockReason.PACKAGE_INSTALLER_BLOCKED
            }
            return null
        }

        // 2. Play Store (always block uninstalling Route-in; optionally block entire Play Store)
        if (lowerPkg == PLAY_STORE_PACKAGE) {
            if (mentionsOurApp && joinedText.contains("uninstall")) {
                return TamperBlockReason.UNINSTALL_ATTEMPT
            }
            if (SystemBlockFeature.PLAY_STORE.key in blockedSystemFeatures) {
                return TamperBlockReason.PLAY_STORE_BLOCKED
            }
            return null
        }

        // 3. Settings & OEM security panels
        if (lowerPkg in settingsPackages || lowerPkg.contains("settings")) {
            if (SystemBlockFeature.GENERAL_SETTINGS.key in blockedSystemFeatures) {
                return TamperBlockReason.GENERAL_SETTINGS_BLOCKED
            }
            if (SystemBlockFeature.DEVICE_ADMIN_SETTINGS.key in features &&
                (lowerClass.contains("deviceadminadd") ||
                    lowerClass.contains("deviceadminsettings") ||
                    lowerClass.contains("deviceadmin") ||
                    (mentionsOurApp && (joinedText.contains("deactivate") || joinedText.contains("device admin"))) ||
                    joinedText.contains("device admin apps"))
            ) {
                return TamperBlockReason.DEVICE_ADMIN_SETTINGS
            }
            if (SystemBlockFeature.DATE_TIME_SETTINGS.key in features &&
                (lowerClass.contains("datetime") ||
                    lowerClass.contains("dateandtime") ||
                    lowerClass.contains("timezonesettings") ||
                    lowerClass.contains("zonepicker"))
            ) {
                return TamperBlockReason.DATE_TIME_SETTINGS
            }
            if (SystemBlockFeature.DEVELOPER_OPTIONS.key in blockedSystemFeatures &&
                (lowerClass.contains("developmentsettings") ||
                    lowerClass.contains("development") ||
                    joinedText.contains("developer options") ||
                    joinedText.contains("usb debugging"))
            ) {
                return TamperBlockReason.DEVELOPER_OPTIONS_BLOCKED
            }
            if (SystemBlockFeature.ACCESSIBILITY_SETTINGS.key in features &&
                (lowerClass.contains("accessibility") || joinedText.contains("accessibility")) &&
                (mentionsOurApp || SystemBlockFeature.ACCESSIBILITY_SETTINGS.key in blockedSystemFeatures)
            ) {
                return TamperBlockReason.ACCESSIBILITY_SETTINGS
            }
            if (SystemBlockFeature.USAGE_ACCESS_SETTINGS.key in features &&
                (lowerClass.contains("usageaccess") || joinedText.contains("usage access")) &&
                (mentionsOurApp || SystemBlockFeature.USAGE_ACCESS_SETTINGS.key in blockedSystemFeatures)
            ) {
                return TamperBlockReason.USAGE_ACCESS_SETTINGS
            }
            if (SystemBlockFeature.APP_INFO_SETTINGS.key in features &&
                mentionsOurApp && (
                    lowerClass.contains("installedappdetails") ||
                        lowerClass.contains("appinfo") ||
                        joinedText.contains("force stop") ||
                        joinedText.contains("uninstall") ||
                        joinedText.contains("clear storage") ||
                        joinedText.contains("clear data")
                    )
            ) {
                return TamperBlockReason.APP_INFO_SETTINGS
            }
        }
        return null
    }
}
