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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sensors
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
import androidx.compose.ui.unit.dp
import com.pulseroutines.app.BuildConfig
import com.pulseroutines.app.domain.model.HardwareSensorInfo
import com.pulseroutines.app.domain.model.ThemeMode
import com.pulseroutines.app.domain.model.UserProfile
import com.pulseroutines.app.domain.model.VaultRecording
import com.pulseroutines.app.ui.components.FrostedGlassCard
import com.pulseroutines.app.ui.components.ProfileAvatar
import com.pulseroutines.app.ui.components.bouncyClick
import com.pulseroutines.app.ui.theme.LocalGlassPalette

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    userProfile: UserProfile,
    hardwareSensors: List<HardwareSensorInfo>,
    recordings: List<VaultRecording>,
    isDeviceAdminActive: Boolean,
    isCheckingUpdate: Boolean,
    downloadProgress: Float?,
    onSelectTheme: (ThemeMode) -> Unit,
    onPickProfilePhoto: () -> Unit,
    onSaveProfile: (UserProfile) -> Unit,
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
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Profile & Settings", style = MaterialTheme.typography.headlineLarge, color = colors.onBackground)
            Text("PulseRoutines v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }

        // Editable Profile Card (Photo, Name, Bio, Contact)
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
                        if (userProfile.emailOrPhone.isNotBlank()) {
                            Text(userProfile.emailOrPhone, style = MaterialTheme.typography.labelSmall, color = glass.coralBg)
                        } else {
                            Text("Tap avatar to change photo", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        }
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
                                Text("Change photo")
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

        // Theme Selector: System / Light / Dark
        item {
            FrostedGlassCard {
                Text("Appearance", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                Spacer(modifier = Modifier.height(2.dp))
                Text("Choose Light frosted glass, true AMOLED Dark, or System default.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(99.dp))
                        .background(colors.background)
                        .border(1.dp, glass.glassBorder, RoundedCornerShape(99.dp))
                        .padding(4.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = themeMode == mode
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
            }
        }

        // In-app GitHub Releases Updater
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
                            Text("Software Update", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Text("Current: v${BuildConfig.VERSION_NAME} • Pulls from GitHub", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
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

        // Local Backup Export / Import (JSON)
        item {
            FrostedGlassCard {
                Text("Local Backup (JSON)", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                Text(
                    "Export all routines, modes, and theme to your device so you never lose them.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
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

        // Quick Lost Mode & Permissions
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
            Button(onClick = onRequestPermissions, shape = RoundedCornerShape(99.dp), modifier = Modifier.fillMaxWidth()) {
                Text("Grant Runtime Permissions (SMS, GPS, Mic, Sensors)")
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

        // Private Recordings Vault
        if (recordings.isNotEmpty()) {
            item {
                Text("PRIVATE RECORDINGS (${recordings.size})", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }
            items(recordings, key = { it.absolutePath }) { clip ->
                FrostedGlassCard(contentPadding = 12.dp, onClick = { if (!clip.isVideo) onPlayClip(clip) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (clip.isVideo) Icons.Rounded.Videocam else Icons.Rounded.AudioFile,
                            contentDescription = null,
                            tint = glass.coralBg
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(clip.fileName, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            val kb = (clip.sizeBytes / 1024L).coerceAtLeast(1L)
                            Text("$kb KB • Private vault", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                        if (!clip.isVideo) {
                            IconButton(onClick = { onPlayClip(clip) }) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = glass.coralBg)
                            }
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
                    "• Network access is used strictly when YOU tap \"Check\" for updates (GitHub Releases only — zero telemetry or cloud sync).\n" +
                        "• Profile, Lost Mode details & SMS passphrases stay encrypted locally (Android Keystore AES-256-GCM + salted SHA-256).\n" +
                        "• Minimal Device Admin requests <force-lock /> only (no wipe or password reset).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}
