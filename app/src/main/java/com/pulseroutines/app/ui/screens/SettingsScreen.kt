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
    val notifEnabled = DeviceControlHelper.isNotificationListenerEnabled(ctx)

    var editingProfile by remember { mutableStateOf(false) }
    var expandLooks by remember { mutableStateOf(false) }
    var expandTextIcons by remember { mutableStateOf(false) }
    var expandBackup by remember { mutableStateOf(false) }
    var expandPermissions by remember { mutableStateOf(false) }
    var expandUpdates by remember { mutableStateOf(false) }
    var expandSensorsVault by remember { mutableStateOf(false) }
    var expandPrivacy by remember { mutableStateOf(false) }

    val focusStatus = remember(expandPermissions) { FocusPermissionHelper.getStatus(ctx) }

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
                        iconBg = Color(0xFF6366F1),
                        title = "History & undo",
                        subtitle = "$changeHistoryCount changes • Tap to undo",
                        onClick = onOpenHistory
                    )

                    StackedDivider()

                    StackedSettingsRow(
                        icon = Icons.Rounded.CloudDownload,
                        iconBg = Color(0xFF0EA5E9),
                        title = "Software update",
                        subtitle = "Route-in v${BuildConfig.VERSION_NAME} • Auto-check ${if (settings.autoCheckUpdatesEnabled) "every 3d" else "OFF"}",
                        onClick = { expandUpdates = !expandUpdates }
                    )
                    AnimatedVisibility(visible = expandUpdates) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val lastCheck = if (settings.lastUpdateCheckMillis > 0L) {
                                "Last checked: ${SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(settings.lastUpdateCheckMillis))}"
                            } else "Pulls latest APK directly from GitHub Releases"
                            Text(lastCheck, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            Button(
                                onClick = onCheckUpdate,
                                enabled = !isCheckingUpdate && downloadProgress == null,
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (isCheckingUpdate) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                } else Text("Check for updates")
                            }
                            if (downloadProgress != null) {
                                LinearProgressIndicator(progress = { downloadProgress }, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(99.dp)))
                                Text("Downloading ${(downloadProgress * 100).toInt()}%…", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Auto-check every 3 days", style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
                                Switch(checked = settings.autoCheckUpdatesEnabled, onCheckedChange = onToggleAutoUpdate)
                            }
                        }
                    }

                    StackedDivider()

                    StackedSettingsRow(
                        icon = Icons.Rounded.Upload,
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
                    StackedSettingsRow(
                        icon = Icons.Rounded.NotificationsActive,
                        iconBg = if (notifEnabled) Color(0xFF16A34A) else Color(0xFFEA580C),
                        title = "Permissions & access",
                        subtitle = "Notif ${if (notifEnabled) "ON" else "OFF"} • Admin ${if (isDeviceAdminActive) "ON" else "OFF"} • Shield ${if (focusStatus.hasAccessibilityEnabled) "ON" else "OFF"}",
                        onClick = { expandPermissions = !expandPermissions }
                    )
                    AnimatedVisibility(visible = expandPermissions) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(onClick = onRequestPermissions, shape = RoundedCornerShape(99.dp), modifier = Modifier.fillMaxWidth()) {
                                Text("Grant SMS, GPS, Camera, Mic, BT & SIM")
                            }
                            OutlinedButton(
                                onClick = { DeviceControlHelper.openNotificationListenerSettings(ctx) },
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (notifEnabled) "Notification Access: ON (Manage)" else "Enable Notification Access")
                            }
                            OutlinedButton(
                                onClick = onEnableDeviceAdmin,
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isDeviceAdminActive) "Force-Lock & Uninstall Guard: ON" else "Enable Force-Lock & Uninstall Guard")
                            }
                            OutlinedButton(
                                onClick = { runCatching { ctx.startActivity(FocusPermissionHelper.accessibilitySettingsIntent()) } },
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (focusStatus.hasAccessibilityEnabled) "Focus-in Accessibility Shield: ON" else "Enable Focus-in Accessibility Shield")
                            }
                            OutlinedButton(
                                onClick = { runCatching { ctx.startActivity(FocusPermissionHelper.usageAccessIntent()) } },
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (focusStatus.hasUsageAccess) "Focus-in Usage Access: ON" else "Enable Focus-in Usage Access")
                            }
                            OutlinedButton(
                                onClick = { runCatching { ctx.startActivity(FocusPermissionHelper.overlaySettingsIntent(ctx)) } },
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (focusStatus.hasOverlayPermission) "Focus-in Overlay Shield: ON" else "Enable Focus-in Overlay Shield")
                            }
                        }
                    }

                    StackedDivider()

                    StackedSettingsRow(
                        icon = Icons.Rounded.PhoneAndroid,
                        iconBg = Color(0xFFEF4444),
                        title = "Lost Mode",
                        subtitle = "Return card, temp wallpaper & siren",
                        onClick = onOpenLostMode
                    )

                    StackedDivider()

                    StackedSettingsRow(
                        icon = Icons.Rounded.Sensors,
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
                        iconBg = Color(0xFFF59E0B),
                        title = "Setup guide",
                        subtitle = "Replay initial futuristic onboarding",
                        onClick = onReplayOnboarding
                    )

                    StackedDivider()

                    StackedSettingsRow(
                        icon = Icons.Rounded.Security,
                        iconBg = Color(0xFF475569),
                        title = "Privacy & security",
                        subtitle = "AES-256-GCM • Zero telemetry",
                        onClick = { expandPrivacy = !expandPrivacy }
                    )
                    AnimatedVisibility(visible = expandPrivacy) {
                        Text(
                            text = "• Network access is used strictly for GitHub Releases update checks (manual or 3-day periodic if enabled — zero telemetry or cloud sync).\n" +
                                "• Profile, Lost Mode details & SMS passphrases stay encrypted locally (Android Keystore AES-256-GCM + salted SHA-256).\n" +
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
