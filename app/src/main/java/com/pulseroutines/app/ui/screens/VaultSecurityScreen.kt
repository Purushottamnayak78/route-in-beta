package com.pulseroutines.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.pulseroutines.app.data.local.ExecutionLogEntity
import com.pulseroutines.app.domain.model.VaultRecording
import com.pulseroutines.app.ui.theme.CardBorder
import com.pulseroutines.app.ui.theme.ObsidianBg
import com.pulseroutines.app.ui.theme.ObsidianSurface
import com.pulseroutines.app.ui.theme.ObsidianSurfaceHigh
import com.pulseroutines.app.ui.theme.TealAccent
import com.pulseroutines.app.ui.theme.TextMuted
import com.pulseroutines.app.ui.theme.TextPrimary
import com.pulseroutines.app.ui.theme.TextSecondary
import com.pulseroutines.app.ui.theme.VioletAccent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VaultSecurityScreen(
    recordings: List<VaultRecording>,
    logs: List<ExecutionLogEntity>,
    isDeviceAdminActive: Boolean,
    onRequestPermissions: () -> Unit,
    onEnableDeviceAdmin: () -> Unit,
    onPlayClip: (VaultRecording) -> Unit,
    onDeleteClip: (VaultRecording) -> Unit,
    onClearLogs: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Vault & Security", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            Text(
                "Zero cloud • Private clips • Permissions & logs",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        // Security Guarantees
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, TealAccent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = TealAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Privacy & Security Architecture", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                SecurityCheckRow("No INTERNET permission — zero telemetry or cloud upload")
                SecurityCheckRow("Owner details encrypted via Android Keystore AES-256-GCM")
                SecurityCheckRow("SMS trigger passphrase stored as salted SHA-256 hash")
                SecurityCheckRow("Minimal Device Admin: force-lock only (no wipe/reset)")
                SecurityCheckRow("Recordings isolated inside app-private filesDir (no backups)")
            }
        }

        // Permissions & Device Admin actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onRequestPermissions,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealAccent, contentColor = ObsidianBg),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Grant Permissions")
                }
                Button(
                    onClick = onEnableDeviceAdmin,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDeviceAdminActive) ObsidianSurfaceHigh else VioletAccent,
                        contentColor = if (isDeviceAdminActive) TealAccent else ObsidianBg
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isDeviceAdminActive) "Admin On" else "Lock Admin")
                }
            }
        }

        item {
            Text(
                "PRIVATE RECORDINGS (${recordings.size})",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }

        if (recordings.isEmpty()) {
            item {
                Text(
                    "Audio/video clips captured by your routines appear privately here (hidden from Gallery).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ObsidianSurface)
                        .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp)
                )
            }
        } else {
            items(recordings, key = { it.absolutePath }) { clip ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ObsidianSurface)
                        .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                        .clickable { if (!clip.isVideo) onPlayClip(clip) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (clip.isVideo) Icons.Rounded.Videocam else Icons.Rounded.AudioFile,
                        contentDescription = null,
                        tint = if (clip.isVideo) VioletAccent else TealAccent
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(clip.fileName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        val kb = (clip.sizeBytes / 1024L).coerceAtLeast(1L)
                        Text("$kb KB • Private vault", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                    }
                    if (!clip.isVideo) {
                        IconButton(onClick = { onPlayClip(clip) }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = TealAccent)
                        }
                    }
                    IconButton(onClick = { onDeleteClip(clip) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = TextMuted)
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
                Text(
                    "EXECUTION LOG (${logs.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                if (logs.isNotEmpty()) {
                    TextButton(onClick = onClearLogs) {
                        Text("Clear", color = TextSecondary)
                    }
                }
            }
        }

        if (logs.isEmpty()) {
            item {
                Text(
                    "No routine executions yet. Tap \"Run Now\" on any routine to test it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        } else {
            items(logs, key = { it.id }) { log ->
                val time = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                    .format(Date(log.timestampMillis))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianSurface)
                        .border(1.dp, CardBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(log.routineName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(time, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                    Text(log.triggerLabel, style = MaterialTheme.typography.labelMedium, color = TealAccent)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(log.summary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun SecurityCheckRow(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = TealAccent,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    }
}
