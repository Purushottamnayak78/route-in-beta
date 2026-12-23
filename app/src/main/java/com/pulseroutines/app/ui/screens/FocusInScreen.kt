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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulseroutines.app.domain.model.InstalledAppRef
import com.pulseroutines.app.focusin.data.BlockAttemptEntity
import com.pulseroutines.app.focusin.domain.BlockRule
import com.pulseroutines.app.focusin.domain.FocusProtectionStatus
import com.pulseroutines.app.focusin.domain.ScheduleTimeEvaluator
import com.pulseroutines.app.ui.components.InfoTooltipButton
import com.pulseroutines.app.ui.components.StackedDivider
import com.pulseroutines.app.ui.components.StackedGroupCard
import com.pulseroutines.app.ui.components.bouncyClick
import com.pulseroutines.app.ui.theme.LocalGlassPalette

/**
 * Integrated Focus-in Digital Wellbeing app blocker matching Route-in's minimal stacked aesthetic.
 */
@Composable
fun FocusInScreen(
    rules: List<BlockRule>,
    attempts: List<BlockAttemptEntity>,
    blockedTodayCount: Int,
    screenTimeTodayMillis: Long,
    protectionStatus: FocusProtectionStatus,
    nowMillis: Long,
    onScrollChanged: (Float) -> Unit = {},
    onToggleRule: (Long, Boolean) -> Unit,
    onEditRule: (BlockRule) -> Unit,
    onDeleteRule: (BlockRule) -> Unit,
    onCreateRule: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenDeviceAdmin: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenOverlay: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    var showShieldChecklist by remember { mutableStateOf(!protectionStatus.isCoreProtectionReady) }

    val scrollPx by remember {
        derivedStateOf { listState.firstVisibleItemIndex * 240f + listState.firstVisibleItemScrollOffset }
    }
    LaunchedEffect(scrollPx) { onScrollChanged(scrollPx) }

    val activeStrictUnlock = ScheduleTimeEvaluator.getLatestActiveStrictUnlockMillis(rules, nowMillis)
    val activeRulesCount = rules.count { ScheduleTimeEvaluator.isActive(it, nowMillis) }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Focus-in", style = MaterialTheme.typography.headlineLarge, color = colors.onBackground)
                    Text(
                        text = when {
                            activeStrictUnlock != null -> "Strict lock • ${ScheduleTimeEvaluator.formatShortDuration(activeStrictUnlock - nowMillis)} left"
                            protectionStatus.isCoreProtectionReady -> "Shield armed • Anti-uninstall ready"
                            else -> "Finish setup to block & guard apps"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (activeStrictUnlock != null) glass.coralBg else colors.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(if (protectionStatus.isCoreProtectionReady) Color(0xFF16A34A).copy(alpha = 0.16f) else glass.coralBg.copy(alpha = 0.16f))
                        .border(
                            1.dp,
                            if (protectionStatus.isCoreProtectionReady) Color(0xFF16A34A).copy(alpha = 0.4f) else glass.coralBg.copy(alpha = 0.4f),
                            RoundedCornerShape(99.dp)
                        )
                        .bouncyClick { showShieldChecklist = !showShieldChecklist }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = if (protectionStatus.isCoreProtectionReady) Color(0xFF16A34A) else glass.coralBg,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${protectionStatus.enabledCount}/5",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (protectionStatus.isCoreProtectionReady) Color(0xFF16A34A) else glass.coralBg
                        )
                    }
                }
            }
        }

        // Minimal stats strip (Active locks | Blocked today | Screen time)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatPillCard("Active", "$activeRulesCount", glass.inkTileBg, glass.inkTileFg, Modifier.weight(1f))
                StatPillCard("Blocked", "$blockedTodayCount", glass.coralBg, glass.coralFg, Modifier.weight(1f))
                StatPillCard(
                    "Today",
                    if (protectionStatus.hasUsageAccess) ScheduleTimeEvaluator.formatShortDuration(screenTimeTodayMillis) else "—",
                    glass.warmCreamBg,
                    glass.warmCreamFg,
                    Modifier.weight(1f)
                )
            }
        }

        // Protection & Anti-Uninstall Checklist
        item {
            AnimatedVisibility(visible = showShieldChecklist) {
                StackedGroupCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Anti-Bypass & Uninstall Guard", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Spacer(modifier = Modifier.width(6.dp))
                            InfoTooltipButton(
                                title = "How Uninstall Prevention Works",
                                explanation = "Accessibility blocks restricted apps and locks Settings/Package Installer/Clock during strict windows. Device Admin blocks direct uninstall in normal mode. Note: blocking uninstall in Android Safe Mode requires Device Owner setup via ADB."
                            )
                        }
                    }
                    StackedDivider()
                    GuardRow("App Blocker (Accessibility)", "Blocks apps & locks Settings tamper", protectionStatus.hasAccessibilityEnabled, onOpenAccessibility)
                    StackedDivider()
                    GuardRow("Anti-Uninstall (Device Admin)", "Blocks uninstall during strict locks", protectionStatus.hasDeviceAdmin, onOpenDeviceAdmin)
                    StackedDivider()
                    GuardRow("Usage Access", "Backup blocker & today's screen time", protectionStatus.hasUsageAccess, onOpenUsageAccess)
                    StackedDivider()
                    GuardRow("Display Over Apps", "Instant block shield presentation", protectionStatus.hasOverlayPermission, onOpenOverlay)
                }
            }
        }

        // Schedules section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Block schedules (${rules.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )
                Text(
                    text = "+ New",
                    style = MaterialTheme.typography.labelLarge,
                    color = glass.coralBg,
                    modifier = Modifier.bouncyClick(onClick = onCreateRule).padding(horizontal = 4.dp)
                )
            }
        }

        if (rules.isEmpty()) {
            item {
                StackedGroupCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClick(onClick = onCreateRule)
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = glass.coralBg, modifier = Modifier.size(30.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("No block schedules yet", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Tap + to block Instagram, YouTube, or any app on a strict time window (e.g., 7:00 PM – 7:00 AM).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item {
                StackedGroupCard {
                    rules.forEachIndexed { idx, rule ->
                        val activeWindow = ScheduleTimeEvaluator.getActiveWindow(rule, nowMillis)
                        val isLocked = activeWindow != null && rule.strictMode
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncyClick(scaleDown = 0.985f) { onEditRule(rule) }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isLocked) glass.coralBg else if (rule.isEnabled) glass.inkTileBg else colors.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = if (isLocked) glass.coralFg else if (rule.isEnabled) glass.inkTileFg else colors.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rule.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                                    Text(
                                        "${ScheduleTimeEvaluator.formatTimeRange(rule.startMinuteOfDay, rule.endMinuteOfDay)} • ${rule.blockedPackages.size} app${if (rule.blockedPackages.size == 1) "" else "s"}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onSurfaceVariant
                                    )
                                    Text(
                                        "${ScheduleTimeEvaluator.formatDaysSummary(rule.daysOfWeek)}${if (rule.strictMode) " • Strict lock" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isLocked) glass.coralBg else colors.onSurfaceVariant
                                    )
                                }
                                if (!isLocked) {
                                    IconButton(onClick = { onDeleteRule(rule) }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Switch(
                                    checked = rule.isEnabled,
                                    onCheckedChange = { onToggleRule(rule.id, it) }
                                )
                            }

                            if (activeWindow != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { activeWindow.progress(nowMillis) },
                                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(99.dp))
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${if (isLocked) "Strictly locked" else "Blocking"} • ${ScheduleTimeEvaluator.formatCountdown(activeWindow.remainingMillis(nowMillis))} left",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.coralBg
                                )
                            }
                        }
                        if (idx != rules.lastIndex) StackedDivider()
                    }
                }
            }
        }

        // Recent blocked attempts
        if (attempts.isNotEmpty()) {
            item {
                Text(
                    text = "Recent blocks",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            item {
                StackedGroupCard {
                    attempts.take(8).forEachIndexed { idx, attempt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (attempt.reason == "APP_BLOCK") Icons.Rounded.Lock else Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = glass.coralBg,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(attempt.ruleName, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                                Text(attempt.packageName.substringAfterLast('.'), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                            Text(
                                text = ScheduleTimeEvaluator.formatEpochTime(attempt.timestampMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        if (idx != attempts.take(8).lastIndex) StackedDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPillCard(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(glass.cardRadius))
            .background(bg)
            .border(1.dp, glass.glassBorder, RoundedCornerShape(glass.cardRadius))
            .padding(14.dp)
    ) {
        Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = fg)
        Text(label, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.78f))
    }
}

@Composable
private fun GuardRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClick(scaleDown = 0.985f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = if (granted) Color(0xFF16A34A) else glass.coralBg,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
        Text(
            text = if (granted) "ON" else "Enable",
            style = MaterialTheme.typography.labelLarge,
            color = if (granted) Color(0xFF16A34A) else glass.coralBg
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusRuleEditorSheet(
    initial: BlockRule?,
    installedApps: List<InstalledAppRef>,
    onDismiss: () -> Unit,
    onSave: (BlockRule) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalGlassPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf(initial?.name ?: "") }
    var startMin by remember { mutableIntStateOf(initial?.startMinuteOfDay ?: 19 * 60) }
    var endMin by remember { mutableIntStateOf(initial?.endMinuteOfDay ?: 7 * 60) }
    var strictMode by remember { mutableStateOf(initial?.strictMode ?: true) }
    val selectedDays = remember {
        mutableStateListOf<Int>().apply {
            addAll(initial?.daysOfWeek ?: setOf(1, 2, 3, 4, 5, 6, 7))
        }
    }
    val selectedApps = remember {
        mutableStateListOf<String>().apply {
            addAll(initial?.blockedPackages.orEmpty())
        }
    }
    var appQuery by remember { mutableStateOf("") }
    var pickingStart by remember { mutableStateOf<Boolean?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val filteredApps = remember(installedApps, appQuery) {
        if (appQuery.isBlank()) installedApps
        else installedApps.filter {
            it.label.contains(appQuery, ignoreCase = true) ||
                it.packageName.contains(appQuery, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "New Focus-in Schedule" else "Edit Schedule",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.onSurface
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorMsg = null },
                label = { Text("Schedule name") },
                placeholder = { Text("e.g., Night Detox, Deep Study") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Start & End Time
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { pickingStart = true }, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                    Text("From ${ScheduleTimeEvaluator.formatMinuteOfDay(startMin)}")
                }
                OutlinedButton(onClick = { pickingStart = false }, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                    Text("To ${ScheduleTimeEvaluator.formatMinuteOfDay(endMin)}")
                }
            }

            // Days of week
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S").forEach { (d, lbl) ->
                    val active = d in selectedDays
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) glass.coralBg else colors.surfaceVariant)
                            .bouncyClick {
                                if (active) selectedDays.remove(d) else selectedDays.add(d)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(lbl, style = MaterialTheme.typography.labelLarge, color = if (active) glass.coralFg else colors.onSurfaceVariant)
                    }
                }
            }

            // Strict No-Bypass & Uninstall Guard toggle
            StackedGroupCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Strict no-bypass lock", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                        Text(
                            "Blocks disabling, editing, deleting, Settings tamper & uninstalling during this window.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Switch(checked = strictMode, onCheckedChange = { strictMode = it })
                }
            }

            // Multi-select apps to block
            Text("Apps to block (${selectedApps.size} selected)", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            OutlinedTextField(
                value = appQuery,
                onValueChange = { appQuery = it },
                placeholder = { Text("Search installed apps…") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.background)
                    .border(1.dp, glass.glassBorder, RoundedCornerShape(16.dp))
            ) {
                items(filteredApps, key = { it.packageName }) { appRef ->
                    val checked = appRef.packageName in selectedApps
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (checked) selectedApps.remove(appRef.packageName) else selectedApps.add(appRef.packageName)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = if (checked) glass.coralBg else colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(appRef.label, color = colors.onSurface, modifier = Modifier.weight(1f))
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { on ->
                                if (on && appRef.packageName !in selectedApps) selectedApps.add(appRef.packageName)
                                else if (!on) selectedApps.remove(appRef.packageName)
                            }
                        )
                    }
                }
            }

            if (errorMsg != null) {
                Text(errorMsg.orEmpty(), color = colors.error, style = MaterialTheme.typography.bodyMedium)
            }

            Button(
                onClick = {
                    when {
                        name.isBlank() -> errorMsg = "Enter a schedule name."
                        selectedDays.isEmpty() -> errorMsg = "Pick at least one day."
                        selectedApps.isEmpty() -> errorMsg = "Select at least one app to block."
                        else -> onSave(
                            BlockRule(
                                id = initial?.id ?: 0L,
                                name = name.trim(),
                                blockedPackages = selectedApps.toSet(),
                                startMinuteOfDay = startMin,
                                endMinuteOfDay = endMin,
                                daysOfWeek = selectedDays.toSet(),
                                isEnabled = initial?.isEnabled ?: true,
                                strictMode = strictMode,
                                createdAtMillis = initial?.createdAtMillis ?: System.currentTimeMillis()
                            )
                        )
                    }
                },
                shape = RoundedCornerShape(99.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(if (initial == null) "Save Focus-in Schedule" else "Save changes")
            }
        }
    }

    pickingStart?.let { isStart ->
        val current = if (isStart) startMin else endMin
        val state = rememberTimePickerState(current / 60, current % 60, false)
        AlertDialog(
            onDismissRequest = { pickingStart = null },
            title = { Text(if (isStart) "Start time" else "End time") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    val picked = state.hour * 60 + state.minute
                    if (isStart) startMin = picked else endMin = picked
                    pickingStart = null
                }) { Text("Done") }
            },
            dismissButton = {
                TextButton(onClick = { pickingStart = null }) { Text("Cancel") }
            }
        )
    }
}
