package com.pulseroutines.app.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulseroutines.app.data.local.ChangeHistoryEntity
import com.pulseroutines.app.data.local.ExecutionLogEntity
import com.pulseroutines.app.ui.components.GradientBorderChip
import com.pulseroutines.app.ui.components.MinimalTopBar
import com.pulseroutines.app.ui.components.StackedDivider
import com.pulseroutines.app.ui.components.StackedGroupCard
import com.pulseroutines.app.ui.components.bouncyClick
import com.pulseroutines.app.ui.theme.LocalGlassPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Minimal stacked History & Editing screen nested inside Settings,
 * directly matching the second attached reference photo.
 */
@Composable
fun HistoryScreen(
    changeHistory: List<ChangeHistoryEntity>,
    executionLogs: List<ExecutionLogEntity>,
    onBack: () -> Unit = {},
    onUndoChange: (ChangeHistoryEntity) -> Unit,
    onClearChanges: () -> Unit,
    onClearExecutions: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    var showExecutions by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        MinimalTopBar(
            title = "History",
            onBack = onBack,
            trailing = {
                TextButton(
                    onClick = { if (showExecutions) onClearExecutions() else onClearChanges() }
                ) {
                    Text("Clear", color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Minimal segmented selector: Changes | Runs
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(99.dp))
                        .background(glass.glassSurface)
                        .border(1.dp, glass.glassBorder, RoundedCornerShape(99.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    GradientBorderChip(
                        label = "Changes (${changeHistory.size})",
                        selected = !showExecutions,
                        modifier = Modifier.weight(1f)
                    ) { showExecutions = false }
                    GradientBorderChip(
                        label = "Runs (${executionLogs.size})",
                        selected = showExecutions,
                        modifier = Modifier.weight(1f)
                    ) { showExecutions = true }
                }
            }

            item {
                Text(
                    text = if (showExecutions) "Automation runs" else "History and editing",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }

            if (!showExecutions) {
                item {
                    StackedGroupCard {
                        if (changeHistory.isEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 22.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Every edit, toggle, creation, or deletion appears here so you can undo in one tap.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        } else {
                            changeHistory.forEachIndexed { idx, entry ->
                                val canUndo = !entry.isUndone && entry.changeType != "IMPORTED"
                                val titleColor = if (entry.isUndone) {
                                    colors.onSurfaceVariant
                                } else {
                                    if (glass.isDark) Color(0xFFFFCFC2) else glass.coralBg
                                }
                                val relTime = formatRelativeTime(entry.timestampMillis)
                                val sub = when {
                                    entry.isUndone -> "$relTime • undone"
                                    canUndo -> "$relTime • tap to undo"
                                    else -> "$relTime • ${entry.summary}"
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .bouncyClick(enabled = canUndo, scaleDown = 0.985f) {
                                            if (canUndo) onUndoChange(entry)
                                        }
                                        .padding(horizontal = 18.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                                        contentDescription = if (canUndo) "Undo" else null,
                                        tint = if (canUndo) colors.onSurface.copy(alpha = 0.85f) else colors.onSurfaceVariant.copy(alpha = 0.35f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${entry.routineName} → ${prettyChangeType(entry.changeType, entry.summary)}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = titleColor
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }

                                if (idx != changeHistory.lastIndex) {
                                    StackedDivider()
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    StackedGroupCard {
                        if (executionLogs.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 22.dp)
                            ) {
                                Text(
                                    text = "No routine runs logged yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        } else {
                            executionLogs.forEachIndexed { idx, log ->
                                val okColor = Color(0xFF16A34A)
                                val errColor = colors.error
                                val relTime = formatRelativeTime(log.timestampMillis)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 15.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background((if (log.isSuccess) okColor else errColor).copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (log.isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                            contentDescription = if (log.isSuccess) "OK" else "Action needed",
                                            tint = if (log.isSuccess) okColor else errColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${log.routineName} → ${if (log.isSuccess) "OK" else "Action needed"}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = if (log.isSuccess) colors.onSurface else errColor
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "$relTime • ${log.triggerLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = log.summary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurfaceVariant.copy(alpha = 0.9f)
                                        )
                                    }
                                }

                                if (idx != executionLogs.lastIndex) {
                                    StackedDivider()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun prettyChangeType(type: String, summary: String): String = when (type) {
    "CREATED" -> "Created"
    "DELETED" -> "Deleted"
    "TOGGLED" -> if (summary.contains("ON", ignoreCase = true)) "On" else "Off"
    "EDITED" -> "Updated"
    "IMPORTED" -> "Imported"
    else -> type.lowercase().replaceFirstChar { it.uppercase() }
}

private fun formatRelativeTime(timestampMs: Long): String {
    val diff = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val mins = diff / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
        mins < 1 -> "Just now"
        mins < 60 -> "${mins}m ago"
        hours < 24 -> "${hours}h ago"
        days < 7 -> "${days}d ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestampMs))
    }
}
