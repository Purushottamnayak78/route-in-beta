package com.pulseroutines.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulseroutines.app.BuildConfig
import com.pulseroutines.app.domain.model.AppSettingsPrefs
import com.pulseroutines.app.domain.model.CardCornerStyle
import com.pulseroutines.app.domain.model.HardwareSensorInfo
import com.pulseroutines.app.domain.model.LightPreset
import com.pulseroutines.app.domain.model.LightRenderStyle
import com.pulseroutines.app.domain.model.PerformanceMode
import com.pulseroutines.app.domain.model.ScreenSpeedMode
import com.pulseroutines.app.domain.model.ThemeMode
import com.pulseroutines.app.domain.model.UserProfile
import com.pulseroutines.app.domain.model.VaultRecording
import com.pulseroutines.app.engine.DeviceControlHelper
import com.pulseroutines.app.focusin.protection.FocusPermissionHelper
import com.pulseroutines.app.ui.components.GradientBorderChip
import com.pulseroutines.app.ui.components.InfoTooltipButton
import com.pulseroutines.app.ui.components.MinimalTopBar
import com.pulseroutines.app.ui.components.ProfileAvatar
import com.pulseroutines.app.ui.components.RouteInLogoMark
import com.pulseroutines.app.ui.components.StackedDivider
import com.pulseroutines.app.ui.components.StackedGroupCard
import com.pulseroutines.app.ui.components.StackedSettingsRow
import com.pulseroutines.app.ui.components.bouncyClick
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pulseroutines.app.ui.theme.LocalGlassPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Minimal stacked Settings hub directly matching reference photo 1:
 * - Profile Hero Card (ringed circular photo, name, chevron to edit)
 * - Performance Card (Performance mode toggle + Screen speed: Phone decides / Fastest / 60 Hz)
 * - "Make it yours" single StackedGroupCard with rounded colored icon badges
 * - History, Theme & colors, Looks, Text & icons, Backup, Permissions, Updates, Sensors/Vault
 * - Developer card at bottom: Developed by: Purushottam Nayak
 */
@Composable
fun SettingsScreen(
    settings: AppSettingsPrefs,
    userProfile: UserProfile,
    hardwareSensors: List<HardwareSensorInfo>,
    recordings: List<VaultRecording>,
    isDeviceAdminActive: Boolean,
    isCheckingUpdate: Boolean,
    downloadProgress: Float?,
    changeHistoryCount: Int,
    onBack: () -> Unit,
    onOpenThemeColors: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenUpdates: () -> Unit,
    pendingRuntimePermissionsCount: Int = 0,
    onApplyWholeLook: (ThemeMode, LightPreset, LightRenderStyle, CardCornerStyle, Float, String) -> Unit,
    onSelectFontScale: (Float) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleClickSound: (Boolean) -> Unit,
    onSelectPerformanceMode: (PerformanceMode) -> Unit,
    onSelectScreenSpeed: (ScreenSpeedMode) -> Unit,
    onToggleAutoUpdate: (Boolean) -> Unit,
    onPickProfilePhoto: () -> Unit,
    onSaveProfile: (UserProfile) -> Unit,
    onReplayOnboarding: () -> Unit,
    onCheckUpdate: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onOpenLostMode: () -> Unit,
    onRequestPermissions: () -> Unit,
    onEnableDeviceAdmin: () -> Unit,
    onPlayClip: (VaultRecording) -> Unit,
    onDeleteClip: (VaultRecording) -> Unit
) {
    val ctx = LocalContext.current
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumeTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var editingProfile by remember { mutableStateOf(false) }
    var expandLooks by remember { mutableStateOf(false) }
    var expandTextIcons by remember { mutableStateOf(false) }
    var expandBackup by remember { mutableStateOf(false) }
    var expandPermissions by remember { mutableStateOf(false) }
    var expandSensorsVault by remember { mutableStateOf(false) }
    var expandProAdb by remember { mutableStateOf(false) }
    var expandPrivacy by remember { mutableStateOf(false) }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val hasSecureSettings = remember(resumeTick, expandProAdb) {
        DeviceControlHelper.hasWriteSecureSettings(ctx)
    }

    val notifEnabled = remember(resumeTick, expandPermissions) {
        DeviceControlHelper.isNotificationListenerEnabled(ctx)
    }
    val focusStatus = remember(resumeTick, expandPermissions, isDeviceAdminActive) {
        FocusPermissionHelper.getStatus(ctx)
    }
    val pendingCount = (if (pendingRuntimePermissionsCount > 0) 1 else 0) +
        (if (!notifEnabled) 1 else 0) +
        (if (!isDeviceAdminActive) 1 else 0) +
        (if (!focusStatus.hasAccessibilityEnabled) 1 else 0) +
        (if (!focusStatus.hasUsageAccess) 1 else 0) +
        (if (!focusStatus.hasOverlayPermission) 1 else 0)

    var draftName by remember { mutableStateOf(userProfile.name) }
    var draftBio by remember { mutableStateOf(userProfile.bio) }
    var draftContact by remember { mutableStateOf(userProfile.emailOrPhone) }

    LaunchedEffect(userProfile) {
        if (draftName.isEmpty() && userProfile.name.isNotEmpty()) draftName = userProfile.name
        if (draftBio.isEmpty() && userProfile.bio.isNotEmpty()) draftBio = userProfile.bio
        if (draftContact.isEmpty() && userProfile.emailOrPhone.isNotEmpty()) draftContact = userProfile.emailOrPhone
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        MinimalTopBar(title = "Settings", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Profile Hero Card (matching photo 1!)
            item {
                StackedGroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClick(scaleDown = 0.985f) { editingProfile = !editingProfile }
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileAvatar(
                            photoPath = userProfile.photoPath,
                            name = userProfile.name,
                            size = 58.dp,
                            showAccentRing = true,
                            modifier = Modifier.bouncyClick(scaleDown = 0.92f, onClick = onPickProfilePhoto)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userProfile.name.ifBlank { "Set up profile" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface
                            )
                            Text(
                                text = userProfile.bio.ifBlank { "Route-in Account • on this phone" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                            if (userProfile.emailOrPhone.isNotBlank()) {
                                Text(
                                    text = userProfile.emailOrPhone,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.coralBg
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Edit profile",
                            tint = colors.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(visible = editingProfile) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StackedDivider()
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = draftName,
                                onValueChange = { draftName = it },
                                label = { Text("Display name") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = draftBio,
                                onValueChange = { draftBio = it },
                                label = { Text("Bio / subtitle") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = draftContact,
                                onValueChange = { draftContact = it },
                                label = { Text("Email or phone") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = onPickProfilePhoto, shape = RoundedCornerShape(99.dp), modifier = Modifier.weight(1f)) {
                                    Text("Crop Photo")
                                }
                                Button(
                                    onClick = {
                                        onSaveProfile(
                                            userProfile.copy(name = draftName, bio = draftBio, emailOrPhone = draftContact)
                                        )
                                        editingProfile = false
                                    },
                                    shape = RoundedCornerShape(99.dp),
                                    modifier = Modifier.weight(1f)
                                ) { Text("Save") }
                            }
                        }
                    }
                }
            }

            // 2. Performance & Screen Speed Card (matching photo 1!)
            item {
                StackedGroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Performance mode", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                                Spacer(modifier = Modifier.width(6.dp))
                                InfoTooltipButton(
                                    title = "Performance Mode",
                                    explanation = "When ON, reduces glow orbs, island shimmer, and spring bounce to keep Route-in lighter and save extra battery."
                                )
                            }
                            Text(
                                "Lighter visuals, fewer effects to save battery",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.performanceMode == PerformanceMode.BATTERY_SAVER,
                            onCheckedChange = { lite ->
                                onSelectPerformanceMode(if (lite) PerformanceMode.BATTERY_SAVER else PerformanceMode.PERFORMANCE)
                            }
                        )
                    }

                    StackedDivider()

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Screen speed", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(glass.coralBg))
                            Spacer(modifier = Modifier.width(6.dp))
                            InfoTooltipButton(
                                title = "Display Refresh Rate",
                                explanation = "Requests your preferred display refresh mode on supported phones like Galaxy S24 Ultra: Phone decides (system default), Fastest (120Hz), or 60 Hz."
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScreenSpeedMode.entries.forEach { speed ->
                                GradientBorderChip(
                                    label = speed.displayName,
                                    selected = settings.screenSpeed == speed,
                                    modifier = Modifier.weight(1f)
                                ) { onSelectScreenSpeed(speed) }
                            }
                        }
                    }
                }
            }

            // 3. "Make it yours" Stacked Settings Group (matching photo 1!)
            item {
                Text(
                    text = "Make it yours",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                StackedGroupCard {
                    StackedSettingsRow(
                        icon = Icons.Rounded.Style,
                        outlinedIcon = Icons.Outlined.Style,
                        iconBg = Color(0xFF2E6BFF),
                        title = "Looks",
                        subtitle = "Whole looks, day and night",
                        onClick = { expandLooks = !expandLooks }
                    )
                    AnimatedVisibility(visible = expandLooks) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Triple("Ocean Black", LightPreset.OCEAN, ThemeMode.BLACK),
                                Triple("Coral Frosted Light", LightPreset.CORAL, ThemeMode.LIGHT),
                                Triple("Aurora Glass Dark", LightPreset.AURORA, ThemeMode.DARK),
                                Triple("Pure Mono OLED", LightPreset.MONO, ThemeMode.BLACK)
                            ).forEach { (label, preset, mode) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(glass.canvas.copy(alpha = 0.45f))
                                        .border(1.dp, glass.glassBorder, RoundedCornerShape(14.dp))
                                        .bouncyClick {
                                            val style = if (label.contains("Aurora")) LightRenderStyle.BANDS else LightRenderStyle.SMOOTH
                                            val glow = if (preset == LightPreset.MONO) 0.25f else 0.78f
                                            onApplyWholeLook(mode, preset, style, CardCornerStyle.BALANCED, glow, label)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
                                    Box(
                                        modifier = Modifier
                                            .size(width = 40.dp, height = 22.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(Brush.linearGradient(listOf(Color(preset.primaryHex), Color(preset.secondaryHex))))
                                    )
                                }
                            }
                        }
                    }

                    StackedDivider()

                    StackedSettingsRow(
                        icon = Icons.Rounded.Contrast,
                        outlinedIcon = Icons.Outlined.Contrast,
                        iconBg = Color(0xFF2563EB),
                        title = "Theme & colors",
                        subtitle = "${settings.lightPreset.displayName} • ${settings.themeMode.displayName} • ${settings.lightStyle.displayName}",
                        onClick = onOpenThemeColors
                    )

                    StackedDivider()

                    val fontLabel = when {
                        settings.fontScale < 0.95f -> "90% size"
                        settings.fontScale > 1.18f -> "124% size"
                        settings.fontScale > 1.06f -> "112% size"
                        else -> "100% size"
                    }
                    StackedSettingsRow(
                        icon = Icons.Rounded.FormatSize,
                        outlinedIcon = Icons.Outlined.TextFields,
                        iconBg = Color(0xFF3B82F6),
                        title = "Text & feel",
                        subtitle = "$fontLabel • Haptics ${if (settings.hapticsEnabled) "ON" else "OFF"} • Sound ${if (settings.clickSoundEnabled) "ON" else "OFF"}",
                        onClick = { expandTextIcons = !expandTextIcons }
                    )
                    AnimatedVisibility(visible = expandTextIcons) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0.90f to "90%", 1.00f to "100%", 1.12f to "112%", 1.24f to "124%").forEach { (s, lbl) ->
                                    GradientBorderChip(
                                        label = lbl,
                                        selected = kotlin.math.abs(settings.fontScale - s) < 0.04f,
                                        modifier = Modifier.weight(1f)
                                    ) { onSelectFontScale(s) }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Haptic feedback", style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
                                Switch(checked = settings.hapticsEnabled, onCheckedChange = onToggleHaptics)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Click sounds", style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
                                Switch(checked = settings.clickSoundEnabled, onCheckedChange = onToggleClickSound)
                            }
                        }
                    }

                    StackedDivider()

                    StackedSettingsRow(
                        icon = Icons.Rounded.History,
                        outlinedIcon = Icons.Outlined.History,
                        iconBg = Color(0xFF6366F1),
                        title = "History & undo",
                        subtitle = "$changeHistoryCount changes • Tap to undo",
                        onClick = onOpenHistory
                    )

                    StackedDivider()

                    StackedSettingsRow(
                        icon = Icons.Rounded.CloudDownload,
                        outlinedIcon = Icons.Outlined.CloudDownload,
                        iconBg = Color(0xFF0EA5E9),
                        title = "Software update",
                        subtitle = "Route-in v${BuildConfig.VERSION_NAME} • Auto-update ${if (settings.autoCheckUpdatesEnabled) "ON" else "OFF"} • Rollback",
                        onClick = onOpenUpdates
                    )

                    StackedDivider()

                    StackedSettingsRow(
                        icon = Icons.Rounded.Upload,
                        outlinedIcon = Icons.Outlined.Upload,
                        iconBg = Color(0xFF14B8A6),
                        title = "Backup & restore",
                        subtitle = "Export or import routines (JSON)",
                        onClick = { expandBackup = !expandBackup }
                    )
                    AnimatedVisibility(visible = expandBackup) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(onClick = onExportBackup, shape = RoundedCornerShape(99.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export")
                            }
                            OutlinedButton(onClick = onImportBackup, shape = RoundedCornerShape(99.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Import")
                            }
                        }
                    }
                }
            }

            // 4. System, Automation & Vault Stacked Group
            item {
                Text(
                    text = "System & security",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                StackedGroupCard {
                    // Only show Permissions & access when at least one permission is pending!
                    if (pendingCount > 0) {
                        StackedSettingsRow(
                            icon = Icons.Rounded.NotificationsActive,
                            outlinedIcon = Icons.Outlined.NotificationsActive,
                            iconBg = Color(0xFFEA580C),
                            title = "Permissions & access",
                            subtitle = "$pendingCount pending • Tap to enable & view guide",
                            onClick = { expandPermissions = !expandPermissions }
                        )
                        AnimatedVisibility(visible = expandPermissions) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (pendingRuntimePermissionsCount > 0) {
                                    Button(onClick = onRequestPermissions, shape = RoundedCornerShape(99.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text("Grant SMS, GPS, Camera, Mic, BT & SIM ($pendingRuntimePermissionsCount left)")
                                    }
                                }
                                if (!notifEnabled) {
                                    OutlinedButton(
                                        onClick = { DeviceControlHelper.openNotificationListenerSettings(ctx) },
                                        shape = RoundedCornerShape(99.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Enable Notification Access")
                                    }
                                }
                                if (!isDeviceAdminActive) {
                                    OutlinedButton(
                                        onClick = onEnableDeviceAdmin,
                                        shape = RoundedCornerShape(99.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Enable Force-Lock & Uninstall Guard")
                                    }
                                }
                                if (!focusStatus.hasAccessibilityEnabled) {
                                    OutlinedButton(
                                        onClick = { runCatching { ctx.startActivity(FocusPermissionHelper.accessibilitySettingsIntent()) } },
                                        shape = RoundedCornerShape(99.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Enable Focus-in Accessibility Shield")
                                    }
                                }
                                if (!focusStatus.hasUsageAccess) {
                                    OutlinedButton(
                                        onClick = { runCatching { ctx.startActivity(FocusPermissionHelper.usageAccessIntent()) } },
                                        shape = RoundedCornerShape(99.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Enable Focus-in Usage Access")
                                    }
                                }
                                if (!focusStatus.hasOverlayPermission) {
                                    OutlinedButton(
                                        onClick = { runCatching { ctx.startActivity(FocusPermissionHelper.overlaySettingsIntent(ctx)) } },
                                        shape = RoundedCornerShape(99.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Enable Focus-in Overlay Shield")
                                    }
                                }

                                // Helpful Restricted Settings Guide for Android 13/14/15
                                if (!focusStatus.hasAccessibilityEnabled || !notifEnabled) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(glass.coralBg.copy(alpha = 0.10f))
                                            .border(1.dp, glass.coralBg.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Seeing \"Restricted setting\"? (Android 13–15)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = glass.coralBg
                                        )
                                        Text(
                                            text = "1. Tap \"Open App Info\" below.\n2. Tap the ⋮ menu in the top-right corner.\n3. Tap \"Allow restricted settings\" and verify.\n4. Return to Accessibility or Notification Access and turn Route-in ON.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    ctx.startActivity(
                                                        Intent(
                                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                            Uri.parse("package:${ctx.packageName}")
                                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    )
                                                }
                                            },
                                            shape = RoundedCornerShape(99.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Open App Info (Allow Restricted Settings)")
                                        }
                                    }
                                }
                            }
                        }

                        StackedDivider()
                    }

                    StackedSettingsRow(
                        icon = Icons.Rounded.PhoneAndroid,
                        outlinedIcon = Icons.Outlined.PhoneAndroid,
                        iconBg = Color(0xFFEF4444),
                        title = "Lost Mode",
                        subtitle = "Return card, temp wallpaper & siren",
                        onClick = onOpenLostMode
                    )

                    StackedDivider()

                    StackedSettingsRow(
                        icon = Icons.Rounded.Security,
                        outlinedIcon = Icons.Outlined.Security,
                        iconBg = if (hasSecureSettings) Color(0xFF16A34A) else Color(0xFF475569),
                        title = "Pro Mode (silent toggles)",
                        subtitle = if (hasSecureSettings) "Active • Silent Data, GPS, Wi-Fi & Power Saving" else "Optional • One-time ADB guide & readiness tip",
                        onClick = { expandProAdb = !expandProAdb }
                    )
                    AnimatedVisibility(visible = expandProAdb) {
                        val adbCmd = "adb shell pm grant ${ctx.packageName} android.permission.WRITE_SECURE_SETTINGS"
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Everyday non-ADB recommendation
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.primaryContainer.copy(alpha = 0.55f))
                                    .border(1.dp, colors.primary.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("No-ADB tip: Keep Data & Location ON", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                                Text(
                                    "Android 10+ prevents apps from flipping Mobile Data, Wi-Fi, or GPS silently without ADB. Keeping Mobile Data & Location ON always lets Lost Mode send live GPS immediately with zero setup.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurface
                                )
                            }

                            // Pro user one-time ADB command box
                            Text(
                                text = if (hasSecureSettings) "✓ WRITE_SECURE_SETTINGS is active" else "For Pro users: 1-time ADB command (persists across updates)",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (hasSecureSettings) Color(0xFF16A34A) else colors.onSurface
                            )
                            Text(
                                text = adbCmd,
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.coralBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(glass.canvas.copy(alpha = 0.55f))
                                    .border(1.dp, glass.glassBorder, RoundedCornerShape(10.dp))
                                    .padding(10.dp)
                            )
                            Button(
                                onClick = {
                                    clipboard.setText(androidx.compose.ui.text.AnnotatedString(adbCmd))
                                    android.widget.Toast.makeText(ctx, "ADB command copied!", android.widget.Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Copy ADB command")
                            }
                            Text(
                                text = "Option A (PC): Enable Developer Options → USB Debugging, connect phone, open Terminal/PowerShell, and paste the command above.\n\nOption B (No PC): Enable Wireless Debugging on Wi-Fi, pair with LADB or Shizuku, and run the same command without the leading \"adb shell\".",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        ctx.startActivity(
                                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Battery: Set to Unrestricted (for 9 AM updates)")
                            }
                        }
                    }

                    StackedDivider()

                    StackedSettingsRow(
                        icon = Icons.Rounded.Sensors,
                        outlinedIcon = Icons.Outlined.Sensors,
                        iconBg = Color(0xFF8B5CF6),
                        title = "Sensors & private vault",
                        subtitle = "${hardwareSensors.size} sensors • ${recordings.size} saved files",
                        onClick = { expandSensorsVault = !expandSensorsVault }
                    )
                    AnimatedVisibility(visible = expandSensorsVault) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (recordings.isNotEmpty()) {
                                Text("Private Vault", style = MaterialTheme.typography.labelLarge, color = glass.coralBg)
                                recordings.forEach { clip ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(glass.canvas.copy(alpha = 0.4f))
                                            .bouncyClick { onPlayClip(clip) }
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                clip.isVideo -> Icons.Rounded.Videocam
                                                clip.isPhoto -> Icons.Rounded.Palette
                                                else -> Icons.Rounded.AudioFile
                                            },
                                            contentDescription = null,
                                            tint = glass.coralBg,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(clip.fileName, style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
                                            val kb = (clip.sizeBytes / 1024L).coerceAtLeast(1L)
                                            Text("$kb KB • Tap to open", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { onPlayClip(clip) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Open", tint = glass.coralBg, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteClip(clip) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                            Text("Detected Hardware Sensors", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                            hardwareSensors.take(15).forEach { s ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(s.name, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface, modifier = Modifier.weight(1f))
                                    Text("${"%.2f".format(s.powerMa)} mA", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    StackedDivider()

                    StackedSettingsRow(
                        icon = Icons.Rounded.AutoAwesome,
                        outlinedIcon = Icons.Outlined.AutoAwesome,
                        iconBg = Color(0xFFF59E0B),
                        title = "Setup guide",
                        subtitle = "Replay initial futuristic onboarding",
                        onClick = onReplayOnboarding
                    )

                    StackedDivider()

                    StackedSettingsRow(
                        icon = Icons.Rounded.Security,
                        outlinedIcon = Icons.Outlined.Security,
                        iconBg = Color(0xFF475569),
                        title = "Privacy & security",
                        subtitle = "AES-256-GCM • Zero telemetry",
                        onClick = { expandPrivacy = !expandPrivacy }
                    )
                    AnimatedVisibility(visible = expandPrivacy) {
                        Text(
                            text = "• Profile, Lost Mode details & SMS passphrases stay encrypted locally (Android Keystore AES-256-GCM + salted SHA-256).\n" +
                                "• Minimal Device Admin requests <force-lock /> only (no wipe or password reset).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }

            // 5. Minimal Developer Card at the very bottom
            item {
                StackedGroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RouteInLogoMark(size = 46.dp, animated = false)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("DEVELOPED BY", style = MaterialTheme.typography.labelSmall, color = glass.coralBg)
                            Text(
                                "Purushottam Nayak",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface
                            )
                            Text(
                                "Route-in v${BuildConfig.VERSION_NAME} • Local-first Android automation",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
