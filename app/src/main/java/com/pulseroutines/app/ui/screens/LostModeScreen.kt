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
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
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
    val colors = MaterialTheme.colorScheme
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

    val draft = LostModeProfile(ownerName, contactPhone, message, rewardNote)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 24.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Lost Mode", style = MaterialTheme.typography.headlineLarge, color = colors.onBackground)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Return wallpaper, emergency siren, and encrypted owner details.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.outline, RoundedCornerShape(24.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("PREVIEW", style = MaterialTheme.typography.labelSmall, color = colors.error)
                Spacer(modifier = Modifier.height(4.dp))
                Text(ownerName.ifBlank { "Your Name" }, style = MaterialTheme.typography.headlineMedium, color = colors.onSurface)
                Text(contactPhone.ifBlank { "Callback Number" }, style = MaterialTheme.typography.titleLarge, color = colors.primary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(message, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
                if (rewardNote.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(rewardNote, style = MaterialTheme.typography.labelMedium, color = colors.primary)
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.primaryContainer.copy(alpha = 0.55f))
                    .border(1.dp, colors.primary.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Best tip: Keep Data & Location ON", style = MaterialTheme.typography.titleSmall, color = colors.primary)
                Text(
                    "Android 10+ restricts apps from turning Mobile Data or GPS on silently without ADB. Keeping both ON ensures live GPS location replies work instantly when lost — with no advanced setup needed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurface
                )
            }
        }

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Encrypted with Android Keystore AES-256", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                }
                OutlinedTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it },
                    label = { Text("Owner name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contactPhone,
                    onValueChange = { contactPhone = it },
                    label = { Text("Callback phone number") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Return message") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rewardNote,
                    onValueChange = { rewardNote = it },
                    label = { Text("Optional reward / note") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onSaveProfile(draft) },
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Save encrypted details")
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { onApplyWallpaper(draft) }, shape = RoundedCornerShape(99.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Wallpaper, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test wallpaper")
                }
                OutlinedButton(onClick = onRestoreWallpaper, enabled = hasWallpaperBackup, shape = RoundedCornerShape(99.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Restore, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restore")
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onTestSiren, shape = RoundedCornerShape(99.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = colors.error)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("5s siren", color = colors.error)
                }
                OutlinedButton(onClick = onStopSiren, shape = RoundedCornerShape(99.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeOff, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Stop audio")
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onPreviewLostScreen,
                shape = RoundedCornerShape(99.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Preview full-screen return card")
            }
        }
    }
}
