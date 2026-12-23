package com.pulseroutines.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.pulseroutines.app.domain.model.Routine
import com.pulseroutines.app.domain.model.UserProfile
import com.pulseroutines.app.engine.SensorMonitorService
import com.pulseroutines.app.engine.TriggerMatcher
import com.pulseroutines.app.ui.components.FrostedGlassCard
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import com.pulseroutines.app.focusin.domain.BlockRule
import com.pulseroutines.app.focusin.domain.FocusProtectionStatus
import com.pulseroutines.app.focusin.domain.ScheduleTimeEvaluator
import com.pulseroutines.app.ui.components.ProfileAvatar
import com.pulseroutines.app.ui.components.RouteInLogoMark
import com.pulseroutines.app.ui.components.StackedDivider
import com.pulseroutines.app.ui.components.StackedGroupCard
import com.pulseroutines.app.ui.components.bouncyClick
import com.pulseroutines.app.ui.theme.LocalGlassPalette

/**
 * Unified Home screen displaying 2 crisp stacked dashboards:
 * 1) Route-in (Automation hero, dotted ruler, Bento grid & active rules)
 * 2) Focus-in (Digital Wellbeing blocker, strict-lock countdown, blocked today & screen time)
 */
@Composable
fun DashboardScreen(
    profile: UserProfile,
    routines: List<Routine>,
    hardwareSensorCount: Int,
    runLogCount: Int,
    hasWallpaperBackup: Boolean,
    isDarkTheme: Boolean = true,
    onToggleThemeMode: () -> Unit = {},
    onCheckUpdate: () -> Unit = {},
    focusRules: List<BlockRule> = emptyList(),
    focusBlockedToday: Int = 0,
    focusScreenTimeMillis: Long = 0L,
    focusProtectionStatus: FocusProtectionStatus = FocusProtectionStatus(),
    onScrollChanged: (Float) -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenFocusIn: () -> Unit = {},
    onOpenDiscovery: () -> Unit = {},
    onOpenHistory: () -> Unit,
    onOpenLostMode: () -> Unit,
    onStopAll: () -> Unit,
    onRestoreWallpaper: () -> Unit,
    onToggleRoutine: (Long, Boolean) -> Unit,
    onRunNow: (Routine) -> Unit,
    onEditRoutine: (Routine) -> Unit
) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()

    val scrollPx by remember {
        derivedStateOf { listState.firstVisibleItemIndex * 240f + listState.firstVisibleItemScrollOffset }
    }
    LaunchedEffect(scrollPx) { onScrollChanged(scrollPx) }

    val enabledCount = routines.count { it.isEnabled }
    val activeSensorRules = routines.count { r ->
        r.isEnabled && r.conditions.any { SensorMonitorService.isSensorCondition(it.type) }
    }
    val animatedEnabled by animateIntAsState(
        targetValue = enabledCount,
        animationSpec = tween(550),
        label = "heroCount"
    )
    val nowMs = System.currentTimeMillis()
    val activeFocusCount = focusRules.count { ScheduleTimeEvaluator.isActive(it, nowMs) }
    val strictUnlockMs = ScheduleTimeEvaluator.getLatestActiveStrictUnlockMillis(focusRules, nowMs)

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Minimal top header: Route-in greeting on left, ringed Profile Photo button on right
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RouteInLogoMark(size = 34.dp, animated = false)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Route-in",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.coralBg
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(glass.coralBg.copy(alpha = 0.14f))
                                    .border(0.5.dp, glass.coralBg.copy(alpha = 0.35f), RoundedCornerShape(99.dp))
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "v${com.pulseroutines.app.BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.coralBg
                                )
                            }
                        }
                        Text(
                            text = profile.name.ifBlank { "Welcome" },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onBackground
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Compact manual update check button (up-arrow icon)
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(glass.glassSurface)
                            .border(1.dp, glass.glassBorder, CircleShape)
                            .bouncyClick(scaleDown = 0.88f, onClick = onCheckUpdate),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = "Check for updates",
                            tint = glass.coralBg,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    // Sleek Light / Dark mode toggle next to Profile Photo
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(glass.glassSurface)
                            .border(1.dp, glass.glassBorder, CircleShape)
                            .bouncyClick(scaleDown = 0.88f, onClick = onToggleThemeMode),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = if (isDarkTheme) "Switch to Light mode" else "Switch to Dark mode",
                            tint = if (isDarkTheme) glass.coralBg else colors.onBackground,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    // Profile Photo replaces Settings gear icon — opens Profile & Settings
                    ProfileAvatar(
                        photoPath = profile.photoPath,
                        name = profile.name,
                        size = 42.dp,
                        showAccentRing = true,
                        modifier = Modifier.bouncyClick(scaleDown = 0.90f, onClick = onOpenSettings)
                    )
                }
            }
        }

        // Oversized editorial hero metric + dotted ruler
        item {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "$animatedEnabled",
                            style = MaterialTheme.typography.displayLarge,
                            color = colors.onBackground
                        )
                        Text(
                            text = if (enabledCount == 1) "active automation" else "active automations",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${routines.size} total",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onBackground
                        )
                        Text(
                            text = "$hardwareSensorCount phone sensors",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Subtle editorial dotted progress ruler (directly inspired by reference)
                val fillRatio = if (routines.isEmpty()) 0.08f
                else (enabledCount.toFloat() / routines.size.toFloat()).coerceIn(0.08f, 1f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                ) {
                    val dotCount = 34
                    val spacing = size.width / (dotCount - 1)
                    val activeDots = (dotCount * fillRatio).toInt()
                    for (i in 0 until dotCount) {
                        val isMajor = i % 5 == 0
                        val color = if (i < activeDots) glass.coralBg else glass.glassBorder
                        val radius = if (isMajor) 3.2.dp.toPx() else 2.dp.toPx()
                        drawCircle(
                            color = color,
                            radius = radius,
                            center = Offset(i * spacing, size.height / 2f)
                        )
                    }
                }
            }
        }

        // Wallpaper restore alert pill when active
        item {
            AnimatedVisibility(visible = hasWallpaperBackup) {
                FrostedGlassCard(
                    containerColor = glass.coralBg.copy(alpha = 0.14f),
                    borderColor = glass.coralBg.copy(alpha = 0.4f),
                    contentPadding = 14.dp,
                    onClick = onRestoreWallpaper
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, tint = glass.coralBg)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Lost wallpaper active", style = MaterialTheme.typography.titleMedium, color = colors.onBackground)
                            Text("Tap to restore your original wallpaper", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Signature 3-tile Asymmetric Bento Grid (Ink Black / Coral / Warm Cream)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Ink Black tile
                Column(
                    modifier = Modifier
                        .weight(1.25f)
                        .height(132.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(glass.inkTileBg)
                        .bouncyClick(onClick = onOpenRoutines)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = glass.inkTileFg.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "${routines.size}",
                            style = MaterialTheme.typography.headlineLarge,
                            color = glass.inkTileFg
                        )
                        Text(
                            text = "Routines & Modes",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.inkTileFg.copy(alpha = 0.72f)
                        )
                    }
                }

                // Coral Terracotta tile
                Column(
                    modifier = Modifier
                        .weight(1.0f)
                        .height(132.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(glass.coralBg)
                        .bouncyClick(onClick = onOpenRoutines)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sensors,
                        contentDescription = null,
                        tint = glass.coralFg,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "$activeSensorRules",
                            style = MaterialTheme.typography.headlineLarge,
                            color = glass.coralFg
                        )
                        Text(
                            text = "Sensor Live",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.coralFg.copy(alpha = 0.88f)
                        )
                    }
                }

                // Warm Cream / Frosted tile
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .height(132.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(glass.warmCreamBg)
                        .border(1.dp, glass.glassBorder, RoundedCornerShape(24.dp))
                        .bouncyClick(onClick = onOpenHistory)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = glass.warmCreamFg,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "$runLogCount",
                            style = MaterialTheme.typography.headlineLarge,
                            color = glass.warmCreamFg
                        )
                        Text(
                            text = "Runs logged",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.warmCreamFg.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        }

        // Dashboard 2: Stacked Focus-in Digital Wellbeing & App Blocker card
        item {
            StackedGroupCard(modifier = Modifier.bouncyClick(scaleDown = 0.985f, onClick = onOpenFocusIn)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (strictUnlockMs != null) glass.coralBg else glass.inkTileBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (strictUnlockMs != null) Icons.Rounded.Lock else Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = if (strictUnlockMs != null) glass.coralFg else glass.inkTileFg,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Focus-in Dashboard",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                        Text(
                            text = when {
                                strictUnlockMs != null -> "Locked • ${ScheduleTimeEvaluator.formatShortDuration(strictUnlockMs - nowMs)} left"
                                focusProtectionStatus.isCoreProtectionReady -> "Shield armed • Anti-uninstall active"
                                else -> "Tap to enable app blocker & guard"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (strictUnlockMs != null) glass.coralBg else colors.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "Open",
                        style = MaterialTheme.typography.labelLarge,
                        color = glass.coralBg
                    )
                }

                StackedDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("$activeFocusCount / ${focusRules.size}", style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
                        Text("Active locks", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("$focusBlockedToday", style = MaterialTheme.typography.titleLarge, color = glass.coralBg)
                        Text("Blocked today", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (focusProtectionStatus.hasUsageAccess) {
                                ScheduleTimeEvaluator.formatShortDuration(focusScreenTimeMillis)
                            } else "—",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.onSurface
                        )
                        Text("Screen time", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                }
            }
        }

        // Discovery card: pre-configured routines & predefined Focus-in schedules from Web Console
        item {
            StackedGroupCard(modifier = Modifier.bouncyClick(scaleDown = 0.985f, onClick = onOpenDiscovery)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(glass.coralBg.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Explore, contentDescription = null, tint = glass.coralBg, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Discover templates", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                        Text("1-tap routines & Focus-in schedules from Web Console", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                    Text("Browse", style = MaterialTheme.typography.labelLarge, color = glass.coralBg)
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
                    text = "Your Automations",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onBackground
                )
                Text(
                    text = "View all",
                    style = MaterialTheme.typography.labelLarge,
                    color = glass.coralBg,
                    modifier = Modifier.bouncyClick(onClick = onOpenRoutines)
                )
            }
        }

        if (routines.isEmpty()) {
            item {
                FrostedGlassCard(onClick = onOpenRoutines) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(glass.coralBg.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = glass.coralBg)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tap + to build your first rule", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Text(
                                "Try Shake phone → Toggle Flashlight, or Android Auto → Wait 2s → Play Audio.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            items(routines.take(5), key = { it.id }) { item ->
                FrostedGlassCard(contentPadding = 14.dp, onClick = { onEditRoutine(item) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            val ifLine = TriggerMatcher.formatBooleanFormula(item.conditions, item.conditionMatchMode).ifBlank { "No conditions" }
                            Text("IF $ifLine • ${item.actions.size} THEN", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(glass.coralBg.copy(alpha = 0.14f))
                                .bouncyClick { onRunNow(item) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Run", tint = glass.coralBg, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(checked = item.isEnabled, onCheckedChange = { onToggleRoutine(item.id, it) })
                    }
                }
            }
        }
    }
}
