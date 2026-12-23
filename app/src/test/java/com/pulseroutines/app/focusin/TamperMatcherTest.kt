package com.pulseroutines.app.focusin

import com.pulseroutines.app.focusin.protection.TamperBlockReason
import com.pulseroutines.app.focusin.protection.TamperMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TamperMatcherTest {

    @Test
    fun allowsEverything_whenNoStrictLockActive() {
        val reason = TamperMatcher.evaluate(
            packageName = "com.google.android.packageinstaller",
            className = "UninstallerActivity",
            visibleTexts = listOf("Route-in", "Do you want to uninstall this app?"),
            appLabel = "Route-in",
            hasActiveStrictLock = false
        )
        assertNull(reason)
    }

    @Test
    fun blocksUninstallOfRouteIn_duringStrictLock() {
        val reason = TamperMatcher.evaluate(
            packageName = "com.google.android.packageinstaller",
            className = "UninstallerActivity",
            visibleTexts = listOf("Route-in", "Uninstall", "Cancel"),
            appLabel = "Route-in",
            hasActiveStrictLock = true
        )
        assertEquals(TamperBlockReason.UNINSTALL_ATTEMPT, reason)
    }

    @Test
    fun allowsUninstallOfOtherApps_duringStrictLock() {
        val reason = TamperMatcher.evaluate(
            packageName = "com.google.android.packageinstaller",
            className = "UninstallerActivity",
            visibleTexts = listOf("Random Game", "Do you want to uninstall this app?"),
            appLabel = "Route-in",
            hasActiveStrictLock = true
        )
        assertNull(reason)
    }

    @Test
    fun blocksDeviceAdminScreen_duringStrictLock() {
        val reason = TamperMatcher.evaluate(
            packageName = "com.android.settings",
            className = "com.android.settings.applications.specialaccess.deviceadmin.DeviceAdminAdd",
            visibleTexts = listOf("Route-in Guard", "Deactivate"),
            appLabel = "Route-in",
            hasActiveStrictLock = true
        )
        assertEquals(TamperBlockReason.DEVICE_ADMIN_SETTINGS, reason)
    }

    @Test
    fun blocksDateTimeSettings_duringStrictLock() {
        val reason = TamperMatcher.evaluate(
            packageName = "com.android.settings",
            className = "com.android.settings.DateTimeSettingsActivity",
            visibleTexts = listOf("Date & time", "Set time"),
            appLabel = "Route-in",
            hasActiveStrictLock = true
        )
        assertEquals(TamperBlockReason.DATE_TIME_SETTINGS, reason)
    }

    @Test
    fun blocksAccessibilityUsageAndAppInfoForRouteIn_duringStrictLock() {
        assertEquals(
            TamperBlockReason.ACCESSIBILITY_SETTINGS,
            TamperMatcher.evaluate(
                packageName = "com.android.settings",
                className = "AccessibilitySettings",
                visibleTexts = listOf("Focus-in App Shield", "Use service"),
                appLabel = "Route-in",
                hasActiveStrictLock = true
            )
        )
        assertEquals(
            TamperBlockReason.USAGE_ACCESS_SETTINGS,
            TamperMatcher.evaluate(
                packageName = "com.android.settings",
                className = "UsageAccessDetails",
                visibleTexts = listOf("Usage access", "Route-in"),
                appLabel = "Route-in",
                hasActiveStrictLock = true
            )
        )
        assertEquals(
            TamperBlockReason.APP_INFO_SETTINGS,
            TamperMatcher.evaluate(
                packageName = "com.android.settings",
                className = "InstalledAppDetails",
                visibleTexts = listOf("Route-in", "Force stop", "Uninstall"),
                appLabel = "Route-in",
                hasActiveStrictLock = true
            )
        )
    }
}
