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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulseroutines.app.data.repository.OptionalTemplates
import com.pulseroutines.app.domain.model.ConditionType
import com.pulseroutines.app.domain.model.Routine
import com.pulseroutines.app.engine.TriggerMatcher
import com.pulseroutines.app.ui.components.FrostedGlassCard
import com.pulseroutines.app.ui.components.bouncyClick
import com.pulseroutines.app.ui.theme.LocalGlassPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutinesScreen(
    allItems: List<Routine>,
    onScrollChanged: (Float) -> Unit = {},
    onCreateNew: (isMode: Boolean) -> Unit,
    onImportTemplate: (Routine) -> Unit,
    onEdit: (Routine) -> Unit,
    onToggle: (Long, Boolean) -> Unit,
    onRunNow: (Routine) -> Unit,
    onDelete: (Routine) -> Unit
) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    var showModes by remember { mutableStateOf(false) }
    var showDiscover by remember { mutableStateOf(false) }

    val scrollPx by remember {
        derivedStateOf { listState.firstVisibleItemIndex * 240f + listState.firstVisibleItemScrollOffset }
    }
    LaunchedEffect(scrollPx) { onScrollChanged(scrollPx) }

    val displayed = remember(allItems, showModes) {
        allItems.filter { it.isMode == showModes }
    }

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
                    Text(
                        text = if (showModes) "Modes" else "Routines",
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.onBackground
                    )
                    Text(
                        text = "Multi-IF sensors & actions",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(glass.glassSurface)
                        .border(1.dp, glass.glassBorder, RoundedCornerShape(99.dp))
                        .bouncyClick { showDiscover = true }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Explore, contentDescription = null, tint = glass.coralBg, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Discover", style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
                    }
                }
            }
        }

        // Frosted segmented pill switcher: Routines | Modes
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(99.dp))
                    .background(glass.glassSurface)
                    .border(1.dp, glass.glassBorder, RoundedCornerShape(99.dp))
                    .padding(4.dp)
            ) {
                listOf(false to "Routines", true to "Modes").forEach { (isModeFlag, label) ->
                    val selected = showModes == isModeFlag
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (selected) glass.inkTileBg else androidx.compose.ui.graphics.Color.Transparent)
                            .bouncyClick(scaleDown = 0.96f) { showModes = isModeFlag }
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

        if (displayed.isEmpty()) {
            item {
                FrostedGlassCard(onClick = { onCreateNew(showModes) }) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(glass.coralBg.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (showModes) Icons.Rounded.Bedtime else Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = glass.coralBg,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (showModes) "No modes yet" else "No routines yet",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap the coral + button to build from scratch with sensors, Multi-IF rules, and actions — or check Discover.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(displayed, key = { it.id }) { item ->
                val icon = when (item.iconKey) {
                    "car" -> Icons.Rounded.DirectionsCar
                    "sleep" -> Icons.Rounded.Bedtime
                    "battery" -> Icons.Rounded.BatterySaver
                    "flash" -> Icons.Rounded.FlashOn
                    else -> Icons.Rounded.Tune
                }
                FrostedGlassCard(contentPadding = 16.dp, onClick = { onEdit(item) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (item.isEnabled) glass.coralBg else colors.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (item.isEnabled) glass.coralFg else colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val ifLine = TriggerMatcher.formatBooleanFormula(item.conditions, item.conditionMatchMode).ifBlank { "No conditions" }
                            Text(
                                text = "If $ifLine",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Switch(checked = item.isEnabled, onCheckedChange = { onToggle(item.id, it) })
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${item.conditions.size} IF • ${item.actions.size} THEN",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.coralBg
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (item.conditions.any { it.type == ConditionType.SMS_KEYWORD && it.secretHash.isBlank() }) {
                                Text("Set SMS key", style = MaterialTheme.typography.labelSmall, color = colors.error, modifier = Modifier.padding(end = 6.dp))
                            }
                            IconButton(onClick = { onRunNow(item) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Run", tint = glass.coralBg)
                            }
                            IconButton(onClick = { onDelete(item) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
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
                    "Optional starting points — customize every IF and THEN freely.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
                OptionalTemplates.all().forEach { template ->
                    FrostedGlassCard(contentPadding = 14.dp, onClick = {
                        showDiscover = false
                        onImportTemplate(template)
                    }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(template.name, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                                Text(template.description, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                            }
                            TextButton(onClick = {
                                showDiscover = false
                                onImportTemplate(template)
                            }) { Text("Use", color = glass.coralBg) }
                        }
                    }
                }
            }
        }
    }
}
