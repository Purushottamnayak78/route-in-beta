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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulseroutines.app.engine.DiscoveryCatalog
import com.pulseroutines.app.engine.DiscoveryFocusTemplate
import com.pulseroutines.app.engine.DiscoveryRoutineTemplate
import com.pulseroutines.app.focusin.domain.ScheduleTimeEvaluator
import com.pulseroutines.app.ui.components.MinimalTopBar
import com.pulseroutines.app.ui.components.StackedDivider
import com.pulseroutines.app.ui.components.StackedGroupCard
import com.pulseroutines.app.ui.components.bouncyClick
import com.pulseroutines.app.ui.theme.LocalGlassPalette

/**
 * Discovery hub displaying pre-configured routines and predefined Focus-in schedules
 * published directly from the Route-in Web Console (discovery/catalog.json).
 */
@Composable
fun DiscoveryScreen(
    catalog: DiscoveryCatalog?,
    isLoading: Boolean,
    existingRoutineNames: Set<String>,
    existingFocusNames: Set<String>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onEnableRoutine: (DiscoveryRoutineTemplate) -> Unit,
    onEnableFocusSchedule: (DiscoveryFocusTemplate) -> Unit
) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    var filterTab by remember { mutableIntStateOf(0) } // 0=All, 1=Routines, 2=Focus-in

    LaunchedEffect(Unit) {
        if (catalog == null && !isLoading) onRefresh()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        MinimalTopBar(
            title = "Discovery",
            onBack = onBack,
            trailing = {
                IconButton(onClick = onRefresh, enabled = !isLoading) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Sync catalog", tint = colors.onBackground)
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live sync status pill
            item {
                val live = catalog?.isFromLiveGitHub == true
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(glass.glassSurface)
                        .border(1.dp, glass.glassBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (live) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = if (live) Color(0xFF16A34A) else colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (live) "Live catalog v${catalog?.catalogVersion ?: 1} synced" else "Offline bundled templates",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurface
                        )
                    }
                    Text(
                        text = if (live) "Web Console" else "Tap ↻",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (live) Color(0xFF16A34A) else glass.coralBg
                    )
                }
            }

            // Filter tabs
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
                    listOf("All", "Routines", "Focus-in").forEachIndexed { idx, label ->
                        val active = filterTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (active) glass.coralBg else Color.Transparent)
                                .bouncyClick { filterTab = idx }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) glass.coralFg else colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            val routinesList = catalog?.routines.orEmpty()
            val focusList = catalog?.focusSchedules.orEmpty()

            if (filterTab == 0 || filterTab == 1) {
                item {
                    Text("Pre-configured routines (${routinesList.size})", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp))
                }
                item {
                    StackedGroupCard {
                        routinesList.forEachIndexed { idx, item ->
                            val alreadyAdded = item.name.lowercase() in existingRoutineNames
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(glass.inkTileBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = glass.inkTileFg, modifier = Modifier.size(19.dp))
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                                        Text("${item.category} • ${item.routine.conditions.size} IF → ${item.routine.actions.size} THEN", style = MaterialTheme.typography.labelSmall, color = glass.coralBg)
                                    }
                                    if (alreadyAdded) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Enabled", tint = Color(0xFF16A34A), modifier = Modifier.size(22.dp))
                                    } else {
                                        Button(
                                            onClick = { onEnableRoutine(item) },
                                            shape = RoundedCornerShape(99.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) { Text("Enable", style = MaterialTheme.typography.labelLarge) }
                                    }
                                }
                                if (item.description.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(item.description, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                                }
                            }
                            if (idx != routinesList.lastIndex) StackedDivider()
                        }
                    }
                }
            }

            if (filterTab == 0 || filterTab == 2) {
                item {
                    Text("Predefined Focus-in schedules (${focusList.size})", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp))
                }
                item {
                    StackedGroupCard {
                        focusList.forEachIndexed { idx, item ->
                            val alreadyAdded = item.name.lowercase() in existingFocusNames
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(glass.coralBg.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = glass.coralBg, modifier = Modifier.size(19.dp))
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                                        Text(
                                            "${ScheduleTimeEvaluator.formatTimeRange(item.rule.startMinuteOfDay, item.rule.endMinuteOfDay)} • ${item.rule.blockedPackages.size} apps • ${ScheduleTimeEvaluator.formatDaysSummary(item.rule.daysOfWeek)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = glass.coralBg
                                        )
                                    }
                                    if (alreadyAdded) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Enabled", tint = Color(0xFF16A34A), modifier = Modifier.size(22.dp))
                                    } else {
                                        Button(
                                            onClick = { onEnableFocusSchedule(item) },
                                            shape = RoundedCornerShape(99.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) { Text("Enable", style = MaterialTheme.typography.labelLarge) }
                                    }
                                }
                                if (item.description.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(item.description, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                                }
                            }
                            if (idx != focusList.lastIndex) StackedDivider()
                        }
                    }
                }
            }
        }
    }
}
