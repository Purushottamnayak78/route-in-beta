package com.pulseroutines.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulseroutines.app.data.repository.OptionalTemplates
import com.pulseroutines.app.domain.model.ConditionType
import com.pulseroutines.app.domain.model.MatchMode
import com.pulseroutines.app.domain.model.Routine
import com.pulseroutines.app.ui.theme.PulseRoutinesTheme

/**
 * Clean minimal One UI 7 inspired screen serving both Modes and Routines tabs.
 * Starts completely clean with zero forced templates; optional examples live in Discover.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutinesScreen(
    isModesTab: Boolean,
    itemsList: List<Routine>,
    hasWallpaperBackup: Boolean,
    onCreateNew: () -> Unit,
    onImportTemplate: (Routine) -> Unit,
    onEdit: (Routine) -> Unit,
    onToggle: (Long, Boolean) -> Unit,
    onRunNow: (Routine) -> Unit,
    onDelete: (Routine) -> Unit,
    onStopAll: () -> Unit,
    onRestoreWallpaper: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var showDiscover by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 24.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Spacious One UI top header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Text(
                    text = if (isModesTab) "Modes" else "Routines",
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isModesTab) {
                        "Create custom modes like Sleep, Driving, or Work."
                    } else {
                        "Combine multiple IF conditions with any THEN actions."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onCreateNew,
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isModesTab) "Add mode" else "Create routine")
                    }
                    OutlinedButton(
                        onClick = { showDiscover = true },
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Discover")
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(onClick = onStopAll) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "Stop active audio/siren",
                            tint = colors.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Restore wallpaper banner only when active
        item {
            AnimatedVisibility(visible = hasWallpaperBackup) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.primaryContainer)
                        .clickable(onClick = onRestoreWallpaper)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, tint = colors.primary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Temp wallpaper active", style = MaterialTheme.typography.titleMedium, color = colors.onPrimaryContainer)
                        Text("Tap to restore original wallpaper", style = MaterialTheme.typography.bodyMedium, color = colors.onPrimaryContainer.copy(alpha = 0.8f))
                    }
                }
            }
        }

        if (itemsList.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.outline, RoundedCornerShape(24.dp))
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isModesTab) Icons.Rounded.Bedtime else Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (isModesTab) "No modes yet" else "No routines yet",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Build your own from scratch with multiple IF conditions and actions — or browse optional examples in Discover.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = onCreateNew, shape = RoundedCornerShape(99.dp)) {
                        Text(if (isModesTab) "Create first mode" else "Create first routine")
                    }
                }
            }
        } else {
            items(itemsList, key = { it.id }) { item ->
                MinimalRoutineCard(
                    routine = item,
                    onEdit = { onEdit(item) },
                    onToggle = { enabled -> onToggle(item.id, enabled) },
                    onRunNow = { onRunNow(item) },
                    onDelete = { onDelete(item) }
                )
            }
        }
    }

    if (showDiscover) {
        ModalBottomSheet(
            onDismissRequest = { showDiscover = false },
            containerColor = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Discover Examples", style = MaterialTheme.typography.headlineMedium, color = colors.onSurface)
                Text(
                    "Optional starting points — edit every IF and THEN freely after adding.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                OptionalTemplates.all().forEach { template ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.background)
                            .border(1.dp, colors.outline, RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(template.name, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Text(
                                template.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(onClick = {
                            showDiscover = false
                            onImportTemplate(template)
                        }) {
                            Text("Use")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalRoutineCard(
    routine: Routine,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onRunNow: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val icon = when (routine.iconKey) {
        "car" -> Icons.Rounded.DirectionsCar
        "sleep" -> Icons.Rounded.Bedtime
        "battery" -> Icons.Rounded.BatterySaver
        else -> Icons.Rounded.Tune
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(colors.surface)
            .border(1.dp, colors.outline, RoundedCornerShape(22.dp))
            .clickable(onClick = onEdit)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (routine.isEnabled) colors.primaryContainer else colors.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (routine.isEnabled) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = routine.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val ifSummary = if (routine.conditions.isEmpty()) {
                    "No conditions"
                } else {
                    val joiner = if (routine.conditionMatchMode == MatchMode.ALL) " & " else " or "
                    routine.conditions.joinToString(joiner) { it.type.displayName }
                }
                Text(
                    text = "If $ifSummary",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Switch(checked = routine.isEnabled, onCheckedChange = onToggle)
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${routine.conditions.size} IF (${routine.conditionMatchMode.label}) • ${routine.actions.size} THEN",
                style = MaterialTheme.typography.labelSmall,
                color = colors.primary
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (routine.conditions.any { it.type == ConditionType.SMS_KEYWORD && it.secretHash.isBlank() }) {
                    Text(
                        text = "Set SMS key",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.error,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }
                IconButton(onClick = onRunNow, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Run now", tint = colors.primary)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
