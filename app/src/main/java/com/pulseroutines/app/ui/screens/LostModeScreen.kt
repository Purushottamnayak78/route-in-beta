package com.pulseroutines.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pulseroutines.app.domain.model.LostModeProfile
import com.pulseroutines.app.ui.theme.AmberAccent
import com.pulseroutines.app.ui.theme.CardBorder
import com.pulseroutines.app.ui.theme.CoralAlert
import com.pulseroutines.app.ui.theme.ObsidianBg
import com.pulseroutines.app.ui.theme.ObsidianSurface
import com.pulseroutines.app.ui.theme.ObsidianSurfaceHigh
import com.pulseroutines.app.ui.theme.TealAccent
import com.pulseroutines.app.ui.theme.TextMuted
import com.pulseroutines.app.ui.theme.TextPrimary
import com.pulseroutines.app.ui.theme.TextSecondary

@Composable
fun LostModeScreen(
    profile: LostModeProfile,
    hasWallpaperBackup: Boolean,
    onSaveProfile: (LostModeProfile) -> Unit,
    onApplyWallpaper: (LostModeProfile) -> Unit,
    onRestoreWallpaper: () -> Unit,
    onTestSiren: () -> Unit,
    onStopSiren: () -> Unit,
    onPreviewLostScreen: () -> Unit
) {
    var ownerName by remember { mutableStateOf(profile.ownerName) }
    var contactPhone by remember { mutableStateOf(profile.contactPhone) }
    var message by remember { mutableStateOf(profile.message) }
    var rewardNote by remember { mutableStateOf(profile.rewardNote) }

    LaunchedEffect(profile) {
        if (ownerName.isEmpty() && profile.ownerName.isNotEmpty()) ownerName = profile.ownerName
        if (contactPhone.isEmpty() && profile.contactPhone.isNotEmpty()) contactPhone = profile.contactPhone
        if (message.isEmpty() && profile.message.isNotEmpty()) message = profile.message
        if (rewardNote.isEmpty() && profile.rewardNote.isNotEmpty()) rewardNote = profile.rewardNote
    }

    val currentDraft = LostModeProfile(ownerName, contactPhone, message, rewardNote)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Lost Mode", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            Text(
                "Encrypted owner return card & emergency siren",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        // Live preview card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(ObsidianSurface)
                    .border(1.5.dp, TealAccent.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("TEMP WALLPAPER PREVIEW", style = MaterialTheme.typography.labelSmall, color = CoralAlert)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = ownerName.ifBlank { "Your Name" },
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = contactPhone.ifBlank { "+91 ••••••••••" },
                    style = MaterialTheme.typography.titleLarge,
                    color = TealAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                if (rewardNote.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(rewardNote, style = MaterialTheme.typography.labelMedium, color = AmberAccent)
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = TealAccent)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "Stored encrypted with Android Keystore AES-256",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                }
                OutlinedTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it },
                    label = { Text("Owner Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contactPhone,
                    onValueChange = { contactPhone = it },
                    label = { Text("Alternate Callback Phone") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Return Message") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rewardNote,
                    onValueChange = { rewardNote = it },
                    label = { Text("Optional Reward / Note") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onSaveProfile(currentDraft) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TealAccent,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Save Encrypted Details")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onApplyWallpaper(currentDraft) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = TealAccent)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test Wallpaper", color = TealAccent)
                }
                OutlinedButton(
                    onClick = onRestoreWallpaper,
                    enabled = hasWallpaperBackup,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restore")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onTestSiren,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = CoralAlert)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("5s Siren Test", color = CoralAlert)
                }
                OutlinedButton(
                    onClick = onStopSiren,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.VolumeOff, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Stop Audio")
                }
            }
        }

        item {
            Button(
                onClick = onPreviewLostScreen,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ObsidianSurfaceHigh,
                    contentColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Preview Full-Screen Return Card")
            }
        }
    }
}
