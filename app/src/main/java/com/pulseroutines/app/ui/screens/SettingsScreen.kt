package com.pulseroutines.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulseroutines.app.BuildConfig
import com.pulseroutines.app.domain.model.AppSettingsPrefs
import com.pulseroutines.app.domain.model.HardwareSensorInfo
import com.pulseroutines.app.domain.model.PerformanceMode
import com.pulseroutines.app.domain.model.ThemeMode
import com.pulseroutines.app.domain.model.UserProfile
import com.pulseroutines.app.domain.model.VaultRecording
import com.pulseroutines.app.ui.components.FrostedGlassCard
import com.pulseroutines.app.ui.components.InfoTooltipButton
import com.pulseroutines.app.ui.components.ProfileAvatar
import com.pulseroutines.app.ui.components.RouteInLogoMark
import com.pulseroutines.app.ui.components.bouncyClick
import com.pulseroutines.app.ui.theme.LocalGlassPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectFontScale: (Float) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleClickSound: (Boolean) -> Unit,
    onSelectPerformanceMode: (PerformanceMode) -> Unit,
    onToggleAutoUpdate: (Boolean) -> Unit,
    onPickProfilePhoto: () -> Unit,
    onSaveProfile: (UserProfile) -> Unit,
    onOpenHistory: () -> Unit,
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
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme

    var editingProfile by remember { mutableStateOf(false) }
    var showSensorsList by remember { mutableStateOf(false) }

    var draftName by remember { mutableStateOf(userProfile.name) }
    var draftBio by remember { mutableStateOf(userProfile.bio) }
    var draftContact by remember { mutableStateOf(userProfile.emailOrPhone) }

    LaunchedEffect(userProfile) {
        if (draftName.isEmpty() && userProfile.name.isNotEmpty()) draftName = userProfile.name
        if (draftBio.isEmpty() && userProfile.bio.isNotEmpty()) draftBio = userProfile.bio
        if (draftContact.isEmpty() && userProfile.emailOrPhone.isNotEmpty()) draftContact = userProfile.emailOrPhone
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header with Back button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(glass.glassSurface)
                        .border(1.dp, glass.glassBorder, CircleShape)
                        .bouncyClick(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.onBackground)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Settings", style = MaterialTheme.typography.headlineLarge, color = colors.onBackground)
                    Text("Route-in v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
            }
        }

        // Editable Profile Card (Photo with EXIF-upright crop/rotate editor, Name, Bio, Contact)
        item {
            FrostedGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.bouncyClick(onClick = onPickProfilePhoto)) {
                        ProfileAvatar(photoPath = userProfile.photoPath, name = userProfile.name, size = 60.dp)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userProfile.name.ifBlank { "Your Name" },
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.onSurface
                        )
                        if (userProfile.bio.isNotBlank()) {
                            Text(userProfile.bio, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                        Text(
                            text = userProfile.emailOrPhone.ifBlank { "Tap avatar to pick, crop & rotate" },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (userProfile.emailOrPhone.isNotBlank()) glass.coralBg else colors.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { editingProfile = !editingProfile }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit profile", tint = colors.onSurfaceVariant)
                    }
                }

                AnimatedVisibility(visible = editingProfile) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                            label = { Text("Bio / details") },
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
                                Text("Crop / Edit Photo")
                            }
                            Button(
                                onClick = {
                                    onSaveProfile(
                                        userProfile.copy(
                                            name = draftName,
                                            bio = draftBio,
                                            emailOrPhone = draftContact
                                        )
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

        // Theme, Font Size, Haptics & Click Sound
        item {
            FrostedGlassCard {
                SettingHeaderRow(
                    title = "Theme",
                    infoTitle = "Theme Mode",
                    infoText = "Switch between Light frosted glass, true AMOLED Dark (saves OLED battery on S24 Ultra), or follow your phone's System setting."
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(99.dp))
                        .background(colors.background)
                        .border(1.dp, glass.glassBorder, RoundedCornerShape(99.dp))
                        .padding(4.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = settings.themeMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (selected) glass.inkTileBg else Color.Transparent)
                                .bouncyClick(scaleDown = 0.94f) { onSelectTheme(mode) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) glass.inkTileFg else colors.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                SettingHeaderRow(
                    title = "Font Size",
                    infoTitle = "App Font Size",
                    infoText = "Scales typography across Route-in independently of your phone's global text size."
                )
                Spacer(modifier = Modifier.height(8.dp))
                val sizeOptions = listOf(0.90f to "Small", 1.00f to "Normal", 1.12f to "Large", 1.24f to "XL")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sizeOptions.forEach { (scale, label) ->
                        val selected = kotlin.math.abs(settings.fontScale - scale) < 0.04f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) glass.coralBg else colors.background)
                                .border(1.dp, if (selected) glass.coralBg else glass.glassBorder, RoundedCornerShape(14.dp))
                                .bouncyClick(scaleDown = 0.94f) { onSelectFontScale(scale) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) glass.coralFg else colors.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(glass.subtleDivider))
                Spacer(modifier = Modifier.height(10.dp))

                ToggleSettingRow(
                    title = "Haptic feedback",
                    subtitle = "Tactile vibration ticks on buttons & nav",
                    checked = settings.hapticsEnabled,
                    infoText = "Plays subtle crisp vibration feedback when pressing buttons, switches, or tabs inside Route-in.",
                    onCheckedChange = onToggleHaptics
                )
                Spacer(modifier = Modifier.height(8.dp))
                ToggleSettingRow(
                    title = "Click sounds",
                    subtitle = "Subtle audio click on taps",
                    checked = settings.clickSoundEnabled,
                    infoText = "Uses Android's built-in low-latency UI click sound on buttons and navigation taps (respects phone silent mode).",
                    onCheckedChange = onToggleClickSound
                )
            }
        }

        // Performance vs Battery Saver mode
        item {
            FrostedGlassCard {
                SettingHeaderRow(
                    title = "Motion & Power Mode",
                    infoTitle = "Performance vs Battery Saver",
                    infoText = "Performance enables full 120Hz bouncy springs, ambient glass orbs, and the scrolling liquid-light island shimmer. Battery Saver trims animations and disables shimmer/orbs to extend battery life."
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    PerformanceMode.entries.forEach { mode ->
                        val selected = settings.performanceMode == mode
                        val bg by animateColorAsState(if (selected) glass.coralBg else colors.background, label = "perfBg")
                        val fg by animateColorAsState(if (selected) glass.coralFg else colors.onSurface, label = "perfFg")
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(bg)
                                .border(1.dp, if (selected) glass.coralBg else glass.glassBorder, RoundedCornerShape(18.dp))
                                .bouncyClick { onSelectPerformanceMode(mode) }
                                .padding(12.dp)
                        ) {
                            Icon(
                                imageVector = if (mode == PerformanceMode.PERFORMANCE) Icons.Rounded.Speed else Icons.Rounded.BatterySaver,
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(mode.displayName, style = MaterialTheme.typography.labelLarge, color = fg)
                            Text(
                                text = if (mode == PerformanceMode.PERFORMANCE) "120Hz shimmer & bounce" else "Minimal motion, saves battery",
                                style = MaterialTheme.typography.labelSmall,
                                color = fg.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }

        // Software Update (Manual Check + 3-day automatic background notification)
        item {
            FrostedGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = glass.coralBg)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Software Update", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                                Spacer(modifier = Modifier.width(6.dp))
                                InfoTooltipButton(
                                    title = "In-App Updater",
                                    explanation = "Checks GitHub Releases directly for newer Route-in APK builds and installs them in-place while preserving all your routines."
                                )
                            }
                            val lastCheck = if (settings.lastUpdateCheckMillis > 0L) {
                                val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                                "Last checked: ${fmt.format(Date(settings.lastUpdateCheckMillis))}"
                            } else {
                                "Current: v${BuildConfig.VERSION_NAME} • GitHub Releases"
                            }
                            Text(lastCheck, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        }
                    }
                    Button(
                        onClick = onCheckUpdate,
                        enabled = !isCheckingUpdate && downloadProgress == null,
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                        } else {
                            Text("Check")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(glass.subtleDivider))
                Spacer(modifier = Modifier.height(8.dp))

                ToggleSettingRow(
                    title = "Auto-check every 3 days",
                    subtitle = "Notify when a new release is ready",
                    checked = settings.autoCheckUpdatesEnabled,
                    infoText = "Schedules a lightweight Android JobScheduler check every 3 days on any network. Posts a notification ONLY when a newer Route-in release is found.",
                    onCheckedChange = onToggleAutoUpdate
                )

                if (downloadProgress != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { downloadProgress },
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(99.dp))
                    )
                    Text(
                        "Downloading update ${(downloadProgress * 100).toInt()}%…",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        // History of changes shortcut
        item {
            FrostedGlassCard(onClick = onOpenHistory) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = glass.coralBg)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("History of Changes", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Text("$changeHistoryCount edits recorded • One-tap Undo", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                    }
                    Text("Open", style = MaterialTheme.typography.labelLarge, color = glass.coralBg)
                }
            }
        }

        // Local Backup Export / Import (JSON)
        item {
            FrostedGlassCard {
                SettingHeaderRow(
                    title = "Local Backup (JSON)",
                    infoTitle = "Local Backup & Restore",
                    infoText = "Exports all routines, modes, boolean AND/OR chains, and theme choice to a single JSON file on your device so you never lose your automations."
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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

        // Quick Lost Mode & Device Admin + Replay Setup Guide
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FrostedGlassCard(
                    modifier = Modifier.weight(1f),
                    contentPadding = 14.dp,
                    onClick = onOpenLostMode
                ) {
                    Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = glass.coralBg)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Lost Mode", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    Text("Wallpaper & siren", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
                FrostedGlassCard(
                    modifier = Modifier.weight(1f),
                    contentPadding = 14.dp,
                    onClick = onEnableDeviceAdmin
                ) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = colors.onSurface)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(if (isDeviceAdminActive) "Admin Active" else "Lock Admin", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    Text("Force-lock only", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onRequestPermissions, shape = RoundedCornerShape(99.dp), modifier = Modifier.weight(1f)) {
                    Text("Permissions")
                }
                OutlinedButton(onClick = onReplayOnboarding, shape = RoundedCornerShape(99.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Setup Guide")
                }
            }
        }

        // Notification Access Card (needed for "Notification received" IF triggers!)
        item {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val notifOk = com.pulseroutines.app.engine.DeviceControlHelper.isNotificationListenerEnabled(ctx)
            FrostedGlassCard(onClick = { com.pulseroutines.app.engine.DeviceControlHelper.openNotificationListenerSettings(ctx) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        SettingHeaderRow(
                            title = if (notifOk) "Notification Access: ON" else "Enable Notification Access",
                            infoTitle = "Notification Trigger Access",
                            infoText = "Android requires you to enable Notification Access once so Route-in can detect incoming app notifications (WhatsApp, Messages, etc.) and trigger your routines."
                        )
                        Text(
                            text = if (notifOk) "Listening locally for Notification received triggers" else "Tap to turn ON so Notification triggers actually fire",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (notifOk) Color(0xFF16A34A) else glass.coralBg
                        )
                    }
                    Text(if (notifOk) "Manage" else "Open", style = MaterialTheme.typography.labelLarge, color = glass.coralBg)
                }
            }
        }

        // Hardware Sensors Inspector
        item {
            FrostedGlassCard(onClick = { showSensorsList = !showSensorsList }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Sensors, contentDescription = null, tint = glass.coralBg)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Available Hardware Sensors", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Text("${hardwareSensors.size} sensors detected on this device", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                    }
                    Icon(
                        imageVector = if (showSensorsList) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant
                    )
                }

                AnimatedVisibility(visible = showSensorsList) {
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        hardwareSensors.take(20).forEach { s ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(s.name, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface, modifier = Modifier.weight(1f))
                                Text("${"%.2f".format(s.powerMa)} mA", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Private Recordings & Photos Vault
        if (recordings.isNotEmpty()) {
            item {
                Text("PRIVATE VAULT (${recordings.size})", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }
            items(recordings, key = { it.absolutePath }) { clip ->
                FrostedGlassCard(contentPadding = 12.dp, onClick = { onPlayClip(clip) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = when {
                                clip.isVideo -> Icons.Rounded.Videocam
                                clip.isPhoto -> Icons.Rounded.PhoneAndroid
                                else -> Icons.Rounded.AudioFile
                            },
                            contentDescription = null,
                            tint = glass.coralBg
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(clip.fileName, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            val kb = (clip.sizeBytes / 1024L).coerceAtLeast(1L)
                            val kind = when {
                                clip.isVideo -> "Video"
                                clip.isPhoto -> "Photo"
                                else -> "Audio"
                            }
                            Text("$kind • $kb KB • Tap to open", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                        IconButton(onClick = { onPlayClip(clip) }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Open", tint = glass.coralBg)
                        }
                        IconButton(onClick = { onDeleteClip(clip) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Security & Privacy Notice
        item {
            FrostedGlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = glass.coralBg)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Privacy & Security", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "• Network access is used strictly for GitHub Releases update checks (manual or 3-day periodic if enabled — zero telemetry or cloud sync).\n" +
                        "• Profile, Lost Mode details & SMS passphrases stay encrypted locally (Android Keystore AES-256-GCM + salted SHA-256).\n" +
                        "• Minimal Device Admin requests <force-lock /> only (no wipe or password reset).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }

        // Developer Card at the very bottom
        item {
            FrostedGlassCard(
                containerColor = glass.inkTileBg,
                borderColor = Color.White.copy(alpha = 0.08f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RouteInLogoMark(size = 52.dp, animated = false)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DEVELOPED BY",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.coralBg
                        )
                        Text(
                            text = "Purushottam Nayak",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = glass.inkTileFg
                        )
                        Text(
                            text = "Route-in v${BuildConfig.VERSION_NAME} • Local-first Android automation",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.inkTileFg.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingHeaderRow(
    title: String,
    infoTitle: String,
    infoText: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(modifier = Modifier.width(6.dp))
        InfoTooltipButton(title = infoTitle, explanation = infoText)
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    infoText: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.width(6.dp))
                InfoTooltipButton(title = title, explanation = infoText)
            }
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
