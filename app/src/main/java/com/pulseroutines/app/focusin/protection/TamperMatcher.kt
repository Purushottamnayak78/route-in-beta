package com.pulseroutines.app.focusin.protection

enum class TamperBlockReason(val title: String, val message: String) {
    UNINSTALL_ATTEMPT(
        title = "Uninstall Protected",
        message = "Route-in (Focus-in) cannot be uninstalled while a strict block schedule is active."
    ),
    DEVICE_ADMIN_SETTINGS(
        title = "Admin Guard Locked",
        message = "Device Admin protection cannot be turned off during an active Focus-in strict lock."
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
        message = "Changing date or time is blocked while a strict Focus-in window is active."
    ),
    USAGE_ACCESS_SETTINGS(
        title = "Usage Access Locked",
        message = "Usage access cannot be revoked while a strict block schedule is running."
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
        hasActiveStrictLock: Boolean
    ): TamperBlockReason? {
        if (!hasActiveStrictLock) return null

        val lowerPkg = packageName.lowercase()
        val lowerClass = className.lowercase()
        val lowerLabel = appLabel.lowercase()
        val joinedText = visibleTexts.joinToString(" | ").lowercase()
        val mentionsOurApp = joinedText.contains(lowerLabel) ||
            joinedText.contains("route-in") ||
            joinedText.contains("focus-in") ||
            joinedText.contains("com.pulseroutines.app") ||
            joinedText.contains("pulseroutines")

        if (lowerPkg in packageInstallerPackages) {
            if (mentionsOurApp && (
                    joinedText.contains("uninstall") ||
                        joinedText.contains("delete") ||
                        joinedText.contains("remove")
                    )
            ) {
                return TamperBlockReason.UNINSTALL_ATTEMPT
            }
            return null
        }

        if (lowerPkg == PLAY_STORE_PACKAGE) {
            if (mentionsOurApp && joinedText.contains("uninstall")) {
                return TamperBlockReason.UNINSTALL_ATTEMPT
            }
            return null
        }

        if (lowerPkg in settingsPackages || lowerPkg.contains("settings")) {
            if (lowerClass.contains("deviceadminadd") || lowerClass.contains("deviceadminsettings")) {
                return TamperBlockReason.DEVICE_ADMIN_SETTINGS
            }
            if (mentionsOurApp && (joinedText.contains("deactivate") || joinedText.contains("device admin"))) {
                return TamperBlockReason.DEVICE_ADMIN_SETTINGS
            }
            if (lowerClass.contains("datetime") ||
                lowerClass.contains("dateandtime") ||
                lowerClass.contains("timezonesettings") ||
                lowerClass.contains("zonepicker")
            ) {
                return TamperBlockReason.DATE_TIME_SETTINGS
            }
            if ((lowerClass.contains("accessibility") || joinedText.contains("accessibility")) && mentionsOurApp) {
                return TamperBlockReason.ACCESSIBILITY_SETTINGS
            }
            if ((lowerClass.contains("usageaccess") || joinedText.contains("usage access")) && mentionsOurApp) {
                return TamperBlockReason.USAGE_ACCESS_SETTINGS
            }
            if (mentionsOurApp && (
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
