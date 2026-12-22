package com.pulseroutines.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulseroutines.app.domain.model.ActionType
import com.pulseroutines.app.domain.model.Routine
import com.pulseroutines.app.domain.model.TriggerType
import com.pulseroutines.app.ui.theme.AmberAccent
import com.pulseroutines.app.ui.theme.AmberContainer
import com.pulseroutines.app.ui.theme.CardBorder
import com.pulseroutines.app.ui.theme.CoralAlert
import com.pulseroutines.app.ui.theme.CoralContainer
import com.pulseroutines.app.ui.theme.ObsidianBg
import com.pulseroutines.app.ui.theme.ObsidianSurface
import com.pulseroutines.app.ui.theme.ObsidianSurfaceHigh
import com.pulseroutines.app.ui.theme.TealAccent
import com.pulseroutines.app.ui.theme.TealContainer
import com.pulseroutines.app.ui.theme.TextMuted
import com.pulseroutines.app.ui.theme.TextPrimary
import com.pulseroutines.app.ui.theme.TextSecondary
import com.pulseroutines.app.ui.theme.VioletAccent
import com.pulseroutines.app.ui.theme.VioletContainer

@Composable
fun RoutinesScreen(
    routines: List<Routine>,
    hasWallpaperBackup: Boolean,
    onCreateNew: () -> Unit,
    onEdit: (Routine) -> Unit,
    onToggle: (Long, Boolean) -> Unit,
    onRunNow: (Routine) -> Unit,
    onDelete: (Routine) -> Unit,
    onStopAll: () -> Unit,
    onRestoreWallpaper: () -> Unit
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PulseRoutines",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Smart IF → THEN automation • 100% offline",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Button(
                    onClick = onCreateNew,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TealAccent,
                        contentColor = ObsidianBg
                    )
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New")
                }
            }
        }

        // Hero status card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(listOf(VioletContainer, TealContainer))
                    )
                    .border(1.dp, CardBorder, RoundedCornerShape(24.dp))
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${routines.count { it.isEnabled }} ACTIVE OF ${routines.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TealAccent
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Standalone Audio & Security Ready",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Car audio plays with transient ducking so your music player resumes automatically.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                IconButton(
                    onClick = onStopAll,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(CoralContainer)
                        .border(1.dp, CoralAlert.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeOff,
                        contentDescription = "Stop siren/audio",
                        tint = CoralAlert
                    )
                }
            }
        }

        // Wallpaper restore banner if Lost-Mode temp wallpaper is active
        item {
            AnimatedVisibility(visible = hasWallpaperBackup) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(AmberContainer)
                        .border(1.dp, AmberAccent.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                        .clickable(onClick = onRestoreWallpaper)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, tint = AmberAccent)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Temp Lost Wallpaper Active",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            "Tap here to restore your original wallpaper.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        items(routines, key = { it.id }) { routine ->
            RoutineCard(
                routine = routine,
                onEdit = { onEdit(routine) },
                onToggle = { enabled -> onToggle(routine.id, enabled) },
                onRunNow = { onRunNow(routine) },
                onDelete = { onDelete(routine) }
            )
        }
    }
}

@Composable
private fun RoutineCard(
    routine: Routine,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onRunNow: () -> Unit,
    onDelete: () -> Unit
) {
    val icon: ImageVector = when (routine.triggerType) {
        TriggerType.ANDROID_AUTO_CONNECTED -> Icons.Rounded.DirectionsCar
        TriggerType.BLUETOOTH_CONNECTED -> Icons.Rounded.Bluetooth
        TriggerType.SMS_KEYWORD -> Icons.Rounded.Security
        TriggerType.HEADPHONES_CONNECTED -> Icons.Rounded.Headphones
        TriggerType.CHARGING_CONNECTED -> Icons.Rounded.Power
        TriggerType.BATTERY_LOW -> Icons.Rounded.BatterySaver
        TriggerType.MANUAL -> Icons.Rounded.TouchApp
    }

    val accent: Color = when (routine.triggerType) {
        TriggerType.SMS_KEYWORD -> CoralAlert
        TriggerType.ANDROID_AUTO_CONNECTED, TriggerType.BLUETOOTH_CONNECTED -> TealAccent
        TriggerType.BATTERY_LOW -> AmberAccent
        else -> VioletAccent
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(ObsidianSurface)
            .border(
                1.dp,
                if (routine.isEnabled) accent.copy(alpha = 0.5f) else CardBorder,
                RoundedCornerShape(22.dp)
            )
            .clickable(onClick = onEdit)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = routine.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (routine.isEnabled) TextPrimary else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = routine.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Switch(
                checked = routine.isEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBg,
                    checkedTrackColor = accent,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = ObsidianSurfaceHigh
                )
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Visual IF -> WAIT -> THEN chip chain
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FlowChip(text = "IF ${routine.triggerType.displayName}", color = accent)
            routine.actions.take(4).forEach { action ->
                Icon(
                    imageVector = Icons.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(14.dp)
                )
                val label = when (action.type) {
                    ActionType.DELAY -> "Wait ${action.durationSeconds}s"
                    ActionType.PLAY_SIREN -> "Siren ${action.durationSeconds}s"
                    ActionType.RECORD_AUDIO -> "Rec ${action.durationSeconds}s"
                    ActionType.RECORD_VIDEO -> "Video ${action.durationSeconds}s"
                    else -> action.label.ifBlank { action.type.displayName }
                }
                FlowChip(text = label, color = TextSecondary, outlined = true)
            }
            if (routine.actions.size > 4) {
                FlowChip(
                    text = "+${routine.actions.size - 4} more",
                    color = VioletAccent,
                    outlined = true
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onRunNow,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = TealAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Run Now", color = TealAccent, style = MaterialTheme.typography.labelLarge)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (routine.triggerType == TriggerType.SMS_KEYWORD && routine.triggerSecretHash.isBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(AmberContainer)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Set passphrase",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberAccent
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete routine",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FlowChip(
    text: String,
    color: Color,
    outlined: Boolean = false
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (outlined) ObsidianSurfaceHigh else color.copy(alpha = 0.16f))
            .then(
                if (outlined) Modifier.border(1.dp, CardBorder, RoundedCornerShape(10.dp))
                else Modifier
            )
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}
