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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pulseroutines.app.data.local.ChangeHistoryEntity
import com.pulseroutines.app.data.local.ExecutionLogEntity
import com.pulseroutines.app.ui.components.FrostedGlassCard
import com.pulseroutines.app.ui.components.bouncyClick
import com.pulseroutines.app.ui.theme.LocalGlassPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Dedicated History Logs section showing:
 * 1) Change History (every create/edit/toggle/delete with one-tap UNDO!)
 * 2) Execution History (every routine run & summary)
 */
@Composable
fun HistoryScreen(
    changeHistory: List<ChangeHistoryEntity>,
    executionLogs: List<ExecutionLogEntity>,
    onScrollChanged: (Float) -> Unit = {},
    onUndoChange: (ChangeHistoryEntity) -> Unit,
    onClearChanges: () -> Unit,
    onClearExecutions: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    var showExecutions by remember { mutableStateOf(false) }

    val scrollPx by remember {
        derivedStateOf { listState.firstVisibleItemIndex * 240f + listState.firstVisibleItemScrollOffset }
    }
    LaunchedEffect(scrollPx) { onScrollChanged(scrollPx) }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("History Logs", style = MaterialTheme.typography.headlineLarge, color = colors.onBackground)
                    Text(
                        text = if (showExecutions) "Routine execution timeline" else "Review edits & undo in one tap",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = { if (showExecutions) onClearExecutions() else onClearChanges() }
                ) {
                    Text("Clear", color = colors.onSurfaceVariant)
                }
            }
        }

        // Frosted 2-way toggle: Changes (Undo) | Runs
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(99.dp))
                    .background(glass.glassSurface)
                    .border(1.dp, glass.glassBorder, RoundedCornerShape(99.dp))
                    .padding(4.dp)
            ) {
                listOf(false to "Changes (Undo)", true to "Runs").forEach { (flag, label) ->
                    val selected = showExecutions == flag
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (selected) glass.inkTileBg else Color.Transparent)
                            .bouncyClick(scaleDown = 0.96f) { showExecutions = flag }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) glass.inkTileFg else colors.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (!showExecutions) {
            if (changeHistory.isEmpty()) {
                item {
                    FrostedGlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = glass.coralBg)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                "Every routine you create, edit, toggle, or delete will appear here with a one-tap Undo button.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(changeHistory, key = { it.id }) { entry ->
                    val time = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                        .format(Date(entry.timestampMillis))
                    val canUndo = !entry.isUndone && entry.changeType != "IMPORTED"

                    FrostedGlassCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(glass.warmCreamBg)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (entry.isUndone) "UNDONE" else entry.changeType,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (entry.isUndone) colors.onSurfaceVariant else glass.coralBg
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(time, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(entry.routineName, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                                Text(entry.summary, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                            }

                            if (canUndo) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(glass.coralBg)
                                        .bouncyClick(scaleDown = 0.90f) { onUndoChange(entry) }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                                        contentDescription = "Undo",
                                        tint = glass.coralFg,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Undo", style = MaterialTheme.typography.labelSmall, color = glass.coralFg)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (executionLogs.isEmpty()) {
                item {
                    FrostedGlassCard {
                        Text("No routine runs logged yet.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                }
            } else {
                items(executionLogs, key = { it.id }) { log ->
                    val time = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                        .format(Date(log.timestampMillis))
                    val badgeBg = if (log.isSuccess) Color(0xFF16A34A).copy(alpha = 0.14f) else colors.errorContainer
                    val badgeFg = if (log.isSuccess) Color(0xFF16A34A) else colors.error
                    FrostedGlassCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(log.routineName, style = MaterialTheme.typography.titleMedium, color = colors.onSurface, modifier = Modifier.weight(1f))
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(badgeBg)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (log.isSuccess) "OK" else "ACTION NEEDED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeFg
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(log.triggerLabel, style = MaterialTheme.typography.labelMedium, color = glass.coralBg, modifier = Modifier.weight(1f))
                            Text(time, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(log.summary, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
