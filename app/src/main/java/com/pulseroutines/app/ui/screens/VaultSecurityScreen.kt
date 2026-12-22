package com.pulseroutines.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.pulseroutines.app.data.local.ExecutionLogEntity
import com.pulseroutines.app.domain.model.ThemeMode
import com.pulseroutines.app.domain.model.VaultRecording
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VaultSecurityScreen(
    themeMode: ThemeMode,
    recordings: List<VaultRecording>,
    logs: List<ExecutionLogEntity>,
    isDeviceAdminActive: Boolean,
    onSelectTheme: (ThemeMode) -> Unit,
    onRequestPermissions: () -> Unit,
    onEnableDeviceAdmin: () -> Unit,
    onPlayClip: (VaultRecording) -> Unit,
    onDeleteClip: (VaultRecording) -> Unit,
    onClearLogs: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 24.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Settings & Vault", style = MaterialTheme.typography.headlineLarge, color = colors.onBackground)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Theme, permissions, private recordings, and security", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }

        // Light / AMOLED Dark / System theme switcher
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.outline, RoundedCornerShape(24.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Appearance", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                Text(
                    "AMOLED Dark uses true #000000 black for Galaxy S24 Ultra battery savings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = themeMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) colors.primary else colors.surfaceVariant)
                                .clickable { onSelectTheme(mode) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) colors.onPrimary else colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Security audit card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.outline, RoundedCornerShape(24.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = colors.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Security & Privacy", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                }
                AuditLine("Zero INTERNET permission — 100% offline")
                AuditLine("Owner details encrypted with Keystore AES-256-GCM")
                AuditLine("SMS passphrase stored as salted SHA-256 hash")
                AuditLine("Minimal Device Admin: force-lock only (no wipe)")
                AuditLine("Recordings isolated inside private filesDir")
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onRequestPermissions, shape = RoundedCornerShape(99.dp), modifier = Modifier.weight(1f)) {
                    Text("Permissions")
                }
                OutlinedButton(onClick = onEnableDeviceAdmin, shape = RoundedCornerShape(99.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isDeviceAdminActive) "Admin on" else "Lock admin")
                }
            }
        }

        item {
            Text(
                "PRIVATE RECORDINGS (${recordings.size})",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
        }

        if (recordings.isEmpty()) {
            item {
                Text(
                    "Clips recorded by your routines appear privately here (hidden from Gallery).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.outline, RoundedCornerShape(18.dp))
                        .padding(16.dp)
                )
            }
        } else {
            items(recordings, key = { it.absolutePath }) { clip ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.outline, RoundedCornerShape(18.dp))
                        .clickable { if (!clip.isVideo) onPlayClip(clip) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (clip.isVideo) Icons.Rounded.Videocam else Icons.Rounded.AudioFile,
                        contentDescription = null,
                        tint = colors.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(clip.fileName, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                        val kb = (clip.sizeBytes / 1024L).coerceAtLeast(1L)
                        Text("$kb KB • Private vault", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                    if (!clip.isVideo) {
                        IconButton(onClick = { onPlayClip(clip) }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = colors.primary)
                        }
                    }
                    IconButton(onClick = { onDeleteClip(clip) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = colors.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("EXECUTION HISTORY (${logs.size})", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                if (logs.isNotEmpty()) {
                    TextButton(onClick = onClearLogs) { Text("Clear") }
                }
            }
        }

        if (logs.isEmpty()) {
            item {
                Text("No routine runs logged yet.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        } else {
            items(logs, key = { it.id }) { log ->
                val time = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(log.timestampMillis))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.outline, RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.routineName, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                        Text(time, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                    Text(log.triggerLabel, style = MaterialTheme.typography.labelMedium, color = colors.primary)
                    Text(log.summary, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AuditLine(text: String) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
    }
}
