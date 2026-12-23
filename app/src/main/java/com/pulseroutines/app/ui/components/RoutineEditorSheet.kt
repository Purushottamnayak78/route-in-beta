package com.pulseroutines.app.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.pulseroutines.app.domain.model.ActionType
import com.pulseroutines.app.domain.model.ConditionJoiner
import com.pulseroutines.app.domain.model.ConditionType
import com.pulseroutines.app.domain.model.ConnectedDevicesState
import com.pulseroutines.app.domain.model.EndBehavior
import com.pulseroutines.app.domain.model.InstalledAppRef
import com.pulseroutines.app.domain.model.MatchMode
import com.pulseroutines.app.domain.model.Routine
import com.pulseroutines.app.domain.model.RoutineAction
import com.pulseroutines.app.domain.model.RoutineCondition
import com.pulseroutines.app.engine.LocationSmsResolver
import com.pulseroutines.app.engine.TriggerMatcher
import com.pulseroutines.app.security.CryptoVault
import com.pulseroutines.app.ui.theme.LocalGlassPalette

/**
 * Full Samsung Modes & Routines style Multi-IF (true mixed AND/OR chains: A AND B OR C)
 * + real device discovery pickers + Multi-THEN visual builder + EndBehavior.
 * Rendered as a full-screen Dialog (never swipe-dismissible) with unsaved-changes guard.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineEditorSheet(
    initial: Routine?,
    defaultIsMode: Boolean,
    installedApps: List<InstalledAppRef>,
    connectedDevices: ConnectedDevicesState = ConnectedDevicesState(),
    existingModes: List<Routine> = emptyList(),
    onRefreshDevices: () -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (Routine) -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val glass = LocalGlassPalette.current

    var name by remember { mutableStateOf(initial?.name ?: "") }
    var isMode by remember { mutableStateOf(initial?.isMode ?: defaultIsMode) }
    var matchMode by remember { mutableStateOf(initial?.conditionMatchMode ?: MatchMode.ALL) }
    var endBehavior by remember { mutableStateOf(initial?.endBehavior ?: EndBehavior.KEEP_CHANGES) }
    var followUpAction by remember { mutableStateOf(initial?.followUpAction) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val conditions = remember {
        mutableStateListOf<RoutineCondition>().apply {
            if (initial != null) addAll(initial.conditions)
        }
    }
    val actions = remember {
        mutableStateListOf<RoutineAction>().apply {
            if (initial != null) addAll(initial.actions)
        }
    }

    var showConditionPicker by remember { mutableStateOf(false) }
    var showActionPicker by remember { mutableStateOf(false) }
    var showFollowUpPicker by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }
    var pickingAudioIndex by remember { mutableIntStateOf(-1) }
    var pickingAppIndex by remember { mutableIntStateOf(-1) }
    var pickingConditionAppIndex by remember { mutableIntStateOf(-1) }
    var timePickerTarget by remember { mutableStateOf<Pair<Int, Boolean>?>(null) } // index to isStart

    val hasChanges = name != (initial?.name ?: "") ||
        isMode != (initial?.isMode ?: defaultIsMode) ||
        endBehavior != (initial?.endBehavior ?: EndBehavior.KEEP_CHANGES) ||
        followUpAction != initial?.followUpAction ||
        conditions.toList() != initial?.conditions.orEmpty() ||
        actions.toList() != initial?.actions.orEmpty()
    val requestClose: () -> Unit = {
        if (hasChanges) showDiscardConfirm = true else onDismiss()
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null && pickingAudioIndex in actions.indices) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val label = uri.lastPathSegment?.substringAfterLast('/') ?: "Selected audio"
            actions[pickingAudioIndex] = actions[pickingAudioIndex].copy(
                uriString = uri.toString(),
                label = label.take(28)
            )
        }
        pickingAudioIndex = -1
    }

    Dialog(
        onDismissRequest = requestClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.surface)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initial == null) {
                        if (isMode) "Create mode" else "Create routine"
                    } else {
                        if (isMode) "Edit mode" else "Edit routine"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onSurface
                )
                IconButton(onClick = requestClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = colors.onSurface)
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorMessage = null
                },
                label = { Text("Name") },
                placeholder = { Text(if (isMode) "e.g., Sleep, Driving, Work" else "e.g., Car Welcome Audio") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Mode vs Routine toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(false to "Routine", true to "Mode").forEach { (flag, label) ->
                    val selected = isMode == flag
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) colors.primaryContainer else colors.background)
                            .border(1.dp, if (selected) colors.primary else colors.outline, RoundedCornerShape(12.dp))
                            .bouncyClick(scaleDown = 0.96f) { isMode = flag }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) colors.primary else colors.onSurfaceVariant
                        )
                    }
                }
            }

            // IF SECTION (supports true mixed boolean chains: A AND B OR C)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.background)
                    .border(1.dp, colors.outline, RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("IF  (${conditions.size})", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    TextButton(onClick = {
                        onRefreshDevices()
                        showConditionPicker = true
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add condition")
                    }
                }

                // Quick boolean preset + live formula preview when 2+ conditions
                AnimatedVisibility(visible = conditions.size >= 2) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(ConditionJoiner.AND to "Set all AND", ConditionJoiner.OR to "Set all OR").forEach { (j, label) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surface)
                                        .border(1.dp, colors.outline, RoundedCornerShape(10.dp))
                                        .bouncyClick(scaleDown = 0.95f) {
                                            matchMode = if (j == ConditionJoiner.AND) MatchMode.ALL else MatchMode.ANY
                                            for (i in 1 until conditions.size) {
                                                conditions[i] = conditions[i].copy(joinWithPrev = j)
                                            }
                                        }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                }
                            }
                        }

                        // Live boolean formula chip
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(glass.coralBg.copy(alpha = 0.10f))
                                .border(1.dp, glass.coralBg.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "Logic: ${TriggerMatcher.formatBooleanFormula(conditions, matchMode)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.coralBg
                            )
                        }
                    }
                }

                if (conditions.isEmpty()) {
                    Text(
                        "Tap \"Add condition\" to pick one or more triggers. Combine them freely with AND / OR.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }

                conditions.forEachIndexed { idx, cond ->
                    // Per-condition AND / OR joiner pill between consecutive conditions
                    if (idx > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f).height(1.dp).background(colors.outline))
                            Spacer(modifier = Modifier.width(8.dp))
                            listOf(ConditionJoiner.AND, ConditionJoiner.OR).forEach { joiner ->
                                val active = cond.joinWithPrev == joiner
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(if (active) glass.coralBg else colors.surface)
                                        .border(1.dp, if (active) glass.coralBg else colors.outline, RoundedCornerShape(99.dp))
                                        .bouncyClick(scaleDown = 0.90f) {
                                            conditions[idx] = cond.copy(joinWithPrev = joiner)
                                            matchMode = if (conditions.drop(1).all { it.joinWithPrev == ConditionJoiner.OR }) MatchMode.ANY else MatchMode.ALL
                                        }
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = joiner.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) glass.coralFg else colors.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f).height(1.dp).background(colors.outline))
                        }
                    }

                    ConditionCard(
                        cond = cond,
                        connectedDevices = connectedDevices,
                        existingModes = existingModes,
                        onRefreshDevices = onRefreshDevices,
                        onUpdate = { updated -> conditions[idx] = updated },
                        onRemove = { conditions.removeAt(idx) },
                        onPickStart = { timePickerTarget = idx to true },
                        onPickEnd = { timePickerTarget = idx to false },
                        onPickConditionApp = { pickingConditionAppIndex = idx }
                    )
                }
            }

            // THEN SECTION
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.background)
                    .border(1.dp, colors.outline, RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("THEN  (${actions.size})", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    TextButton(onClick = { showActionPicker = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add action")
                    }
                }

                if (actions.isEmpty()) {
                    Text(
                        "Tap \"Add action\" to build your step-by-step automation.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }

                actions.forEachIndexed { idx, action ->
                    ActionCard(
                        index = idx,
                        total = actions.size,
                        action = action,
                        onUpdate = { updated -> actions[idx] = updated },
                        onMoveUp = {
                            if (idx > 0) {
                                val item = actions.removeAt(idx)
                                actions.add(idx - 1, item)
                            }
                        },
                        onMoveDown = {
                            if (idx < actions.lastIndex) {
                                val item = actions.removeAt(idx)
                                actions.add(idx + 1, item)
                            }
                        },
                        onRemove = { actions.removeAt(idx) },
                        onPickAudio = {
                            pickingAudioIndex = idx
                            audioPicker.launch(arrayOf("audio/*"))
                        },
                        onPickApp = { pickingAppIndex = idx }
                    )
                }
            }

            // AFTER ROUTINE ENDS SECTION
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.background)
                    .border(1.dp, colors.outline, RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("After routine ends", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                EndBehavior.entries.forEach { option ->
                    val selected = endBehavior == option
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) colors.primaryContainer else colors.surface)
                            .border(1.dp, if (selected) colors.primary else colors.outline, RoundedCornerShape(12.dp))
                            .bouncyClick(scaleDown = 0.98f) { endBehavior = option }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(option.displayName, style = MaterialTheme.typography.titleSmall, color = if (selected) colors.primary else colors.onSurface)
                            Text(option.description, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        }
                    }
                }
                AnimatedVisibility(visible = endBehavior == EndBehavior.RUN_FOLLOWUP) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = followUpAction?.let { "Follow-up: ${it.label.ifBlank { it.type.displayName }}" }
                                ?: "No follow-up action chosen",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { showFollowUpPicker = true }) {
                            Text(if (followUpAction == null) "Choose" else "Change")
                        }
                    }
                }
            }

            if (errorMessage != null) {
                Text(errorMessage.orEmpty(), color = colors.error, style = MaterialTheme.typography.bodyMedium)
            }

            Button(
                onClick = {
                    val trimmed = name.trim()
                    when {
                        trimmed.isBlank() -> errorMessage = "Enter a name for this ${if (isMode) "mode" else "routine"}."
                        conditions.isEmpty() -> errorMessage = "Add at least one IF condition."
                        actions.isEmpty() -> errorMessage = "Add at least one THEN action."
                        actions.any {
                            it.type == ActionType.SEND_LIVE_LOCATION &&
                                it.intValue == LocationSmsResolver.MODE_PREDEFINED &&
                                LocationSmsResolver.parsePhoneList(it.textValue).isEmpty()
                        } -> errorMessage = "Enter at least one recipient phone number for Send live location SMS (or choose SMS sender)."
                        conditions.any {
                            it.type == ConditionType.SMS_KEYWORD && it.secretHash.isBlank() && it.textParam.isBlank()
                        } -> errorMessage = "Add at least one keyword (or secret passphrase) for your Message received condition."
                        endBehavior == EndBehavior.RUN_FOLLOWUP && followUpAction == null ->
                            errorMessage = "Choose a follow-up action for 'After routine ends'."
                        else -> {
                            onSave(
                                Routine(
                                    id = initial?.id ?: 0L,
                                    name = trimmed,
                                    description = "${TriggerMatcher.formatBooleanFormula(conditions, matchMode)} → ${actions.size} THEN",
                                    isMode = isMode,
                                    iconKey = initial?.iconKey ?: if (isMode) "sleep" else "routine",
                                    isEnabled = initial?.isEnabled ?: true,
                                    conditionMatchMode = matchMode,
                                    conditions = conditions.toList(),
                                    actions = actions.toList(),
                                    cooldownSeconds = initial?.cooldownSeconds ?: 30,
                                    lastTriggeredMillis = initial?.lastTriggeredMillis ?: 0L,
                                    createdAtMillis = initial?.createdAtMillis ?: System.currentTimeMillis(),
                                    endBehavior = endBehavior,
                                    followUpAction = if (endBehavior == EndBehavior.RUN_FOLLOWUP) followUpAction else null
                                )
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(99.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(if (initial == null) "Save" else "Save changes")
            }
        }
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            containerColor = colors.surface,
            title = { Text("Discard changes?") },
            text = { Text("You have unsaved changes to this ${if (isMode) "mode" else "routine"}.") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardConfirm = false
                    onDismiss()
                }) { Text("Discard", color = colors.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) { Text("Keep editing") }
            }
        )
    }

    if (showFollowUpPicker) {
        CategorizedPickerDialog(
            title = "Choose follow-up action",
            items = ActionType.entries.map { PickerEntry(it.category, it.displayName, it.shortDescription, it) },
            onDismiss = { showFollowUpPicker = false },
            onSelect = { type ->
                followUpAction = RoutineAction(
                    type = type,
                    durationSeconds = when (type) {
                        ActionType.DELAY -> 2
                        ActionType.PLAY_SIREN -> 30
                        ActionType.RECORD_AUDIO -> 15
                        ActionType.RECORD_VIDEO -> 10
                        else -> 0
                    },
                    intValue = if (type == ActionType.SET_BRIGHTNESS) 50 else 100,
                    boolValue = true,
                    label = type.displayName
                )
                showFollowUpPicker = false
            }
        )
    }

    // Condition picker dialog (categorized)
    if (showConditionPicker) {
        CategorizedPickerDialog(
            title = "Add IF condition",
            items = ConditionType.entries.map { PickerEntry(it.category, it.displayName, it.subtitle, it) },
            onDismiss = { showConditionPicker = false },
            onSelect = { type ->
                conditions.add(
                    RoutineCondition(
                        type = type,
                        intParam = if (type == ConditionType.BATTERY_BELOW) 20 else if (type == ConditionType.BATTERY_ABOVE) 80 else 2,
                        label = type.displayName
                    )
                )
                showConditionPicker = false
            }
        )
    }

    // Action picker dialog (categorized)
    if (showActionPicker) {
        CategorizedPickerDialog(
            title = "Add THEN action",
            items = ActionType.entries.map { PickerEntry(it.category, it.displayName, it.shortDescription, it) },
            onDismiss = { showActionPicker = false },
            onSelect = { type ->
                val defaultSec = when (type) {
                    ActionType.DELAY -> 2
                    ActionType.PLAY_SIREN -> 120
                    ActionType.RECORD_AUDIO -> 30
                    ActionType.RECORD_VIDEO -> 15
                    else -> 0
                }
                val defaultInt = when (type) {
                    ActionType.SET_BRIGHTNESS -> 25
                    ActionType.SET_RINGER_MODE -> 1
                    ActionType.TOGGLE_FLASHLIGHT -> 2
                    ActionType.RECORD_VIDEO -> 0 // 0 = Rear, 1 = Front
                    ActionType.TAKE_PHOTO -> 0 // 0 = Rear, 1 = Front
                    ActionType.SEND_LIVE_LOCATION -> LocationSmsResolver.MODE_PREDEFINED
                    else -> 100
                }
                val defaultLabel = when (type) {
                    ActionType.SEND_LIVE_LOCATION -> LocationSmsResolver.summarizeLabel(defaultInt, "")
                    ActionType.TOGGLE_FLASHLIGHT -> "Toggle flashlight"
                    ActionType.RECORD_VIDEO -> "Record 15s (Rear Cam)"
                    ActionType.TAKE_PHOTO -> "Take photo (Rear Cam)"
                    ActionType.RECORD_AUDIO -> "Record audio (30s)"
                    ActionType.TOGGLE_WIFI -> "Turn Wi-Fi ON"
                    ActionType.TOGGLE_MOBILE_DATA -> "Turn Mobile Data ON"
                    ActionType.TOGGLE_LOCATION -> "Turn Location ON"
                    ActionType.TOGGLE_BATTERY_SAVER -> "Turn Power Saving ON"
                    else -> type.displayName
                }
                actions.add(
                    RoutineAction(
                        type = type,
                        durationSeconds = defaultSec,
                        intValue = defaultInt,
                        boolValue = true,
                        label = defaultLabel
                    )
                )
                showActionPicker = false
            }
        )
    }

    // App picker dialog for OPEN_APP action
    if (pickingAppIndex in actions.indices) {
        AlertDialog(
            onDismissRequest = { pickingAppIndex = -1 },
            containerColor = colors.surface,
            title = { Text("Choose app to open") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(installedApps, key = { it.packageName }) { appRef ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    actions[pickingAppIndex] = actions[pickingAppIndex].copy(
                                        textValue = appRef.packageName,
                                        label = "Open ${appRef.label}"
                                    )
                                    pickingAppIndex = -1
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Apps, contentDescription = null, tint = colors.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(appRef.label, color = colors.onSurface)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingAppIndex = -1 }) { Text("Close") }
            }
        )
    }

    // App picker dialog for APP_OPENED / GAME_PLAYED conditions
    if (pickingConditionAppIndex in conditions.indices) {
        AlertDialog(
            onDismissRequest = { pickingConditionAppIndex = -1 },
            containerColor = colors.surface,
            title = { Text("Choose app trigger") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(installedApps, key = { it.packageName }) { appRef ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    conditions[pickingConditionAppIndex] = conditions[pickingConditionAppIndex].copy(
                                        textParam = appRef.packageName,
                                        label = appRef.label
                                    )
                                    pickingConditionAppIndex = -1
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Apps, contentDescription = null, tint = colors.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(appRef.label, color = colors.onSurface)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingConditionAppIndex = -1 }) { Text("Close") }
            }
        )
    }

    // Time picker modal for TIME_PERIOD / SPECIFIC_TIME condition
    timePickerTarget?.let { (idx, isStart) ->
        if (idx in conditions.indices) {
            val currentMin = if (isStart) conditions[idx].startMinute else conditions[idx].endMinute
            val pickerState = rememberTimePickerState(currentMin / 60, currentMin % 60, false)
            AlertDialog(
                onDismissRequest = { timePickerTarget = null },
                containerColor = colors.surface,
                title = { Text(if (isStart) "Start time" else "End time") },
                text = { TimePicker(state = pickerState) },
                confirmButton = {
                    TextButton(onClick = {
                        val picked = pickerState.hour * 60 + pickerState.minute
                        conditions[idx] = if (isStart) {
                            conditions[idx].copy(startMinute = picked)
                        } else {
                            conditions[idx].copy(endMinute = picked)
                        }
                        timePickerTarget = null
                    }) { Text("Done") }
                },
                dismissButton = {
                    TextButton(onClick = { timePickerTarget = null }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
private fun ConditionCard(
    cond: RoutineCondition,
    connectedDevices: ConnectedDevicesState,
    existingModes: List<Routine>,
    onRefreshDevices: () -> Unit,
    onUpdate: (RoutineCondition) -> Unit,
    onRemove: () -> Unit,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit,
    onPickConditionApp: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalGlassPalette.current
    var smsDraft by remember { mutableStateOf("") }
    var sendersDraft by remember { mutableStateOf(cond.trustedSenders.joinToString(", ")) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.outline, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(cond.type.displayName, style = MaterialTheme.typography.titleMedium, color = colors.onSurface, modifier = Modifier.weight(1f))
            IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Remove condition", tint = colors.onSurfaceVariant)
            }
        }

        when (cond.type) {
            ConditionType.MODE_ACTIVE -> {
                if (existingModes.isEmpty()) {
                    Text("Create a Mode first to trigger when it is active.", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                } else {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        existingModes.forEach { m ->
                            val selected = cond.textParam == m.name
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(if (selected) colors.primary else colors.surfaceVariant)
                                    .bouncyClick { onUpdate(cond.copy(textParam = m.name, label = m.name)) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(m.name, style = MaterialTheme.typography.labelSmall, color = if (selected) colors.onPrimary else colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            ConditionType.SHAKE_PHONE -> {
                Text("Shake sensitivity", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(11 to "Gentle", 15 to "Normal", 20 to "Hard").forEach { (thresh, label) ->
                        val active = (if (cond.intParam in 7..35) cond.intParam else 15) == thresh
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) colors.primary else colors.surfaceVariant)
                                .bouncyClick { onUpdate(cond.copy(intParam = thresh, label = "Shake ($label)")) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(label, color = if (active) colors.onPrimary else colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            ConditionType.LIGHT_BELOW, ConditionType.LIGHT_ABOVE -> {
                OutlinedTextField(
                    value = (if (cond.intParam > 0) cond.intParam else if (cond.type == ConditionType.LIGHT_BELOW) 20 else 500).toString(),
                    onValueChange = { raw ->
                        val lux = (raw.filter { it.isDigit() }.toIntOrNull() ?: 20).coerceIn(1, 50_000)
                        onUpdate(cond.copy(intParam = lux))
                    },
                    label = { Text("Light threshold (lux)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            ConditionType.BLUETOOTH_DEVICE -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (connectedDevices.hasBluetoothPerm) {
                            "Paired Bluetooth devices (${connectedDevices.bluetoothDevices.size})"
                        } else {
                            "Grant Bluetooth permission to fetch paired devices"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                    TextButton(onClick = onRefreshDevices) { Text("Refresh") }
                }

                if (connectedDevices.bluetoothDevices.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        connectedDevices.bluetoothDevices.forEach { dev ->
                            val selected = cond.textParam.equals(dev.name, ignoreCase = true) ||
                                (dev.address.isNotBlank() && cond.textParam.equals(dev.address, ignoreCase = true))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(if (selected) glass.coralBg else colors.surfaceVariant)
                                    .bouncyClick {
                                        onUpdate(cond.copy(textParam = dev.name, label = dev.name))
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (dev.isConnected) "● ${dev.name}" else dev.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) glass.coralFg else colors.onSurface
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = cond.textParam,
                    onValueChange = { onUpdate(cond.copy(textParam = it, label = it.ifBlank { "Any Bluetooth" })) },
                    label = { Text("Selected device / name filter (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            ConditionType.WIFI_NETWORK -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val ssidLabel = when {
                        connectedDevices.currentWifiSsid.isNotBlank() -> "Connected: ${connectedDevices.currentWifiSsid}"
                        !connectedDevices.hasLocationPerm -> "Grant Location permission to read Wi-Fi name"
                        connectedDevices.isWifiOn -> "Wi-Fi ON (not connected)"
                        else -> "Wi-Fi is OFF"
                    }
                    Text(ssidLabel, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
                    TextButton(onClick = onRefreshDevices) { Text("Scan") }
                }

                if (connectedDevices.currentWifiSsid.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            onUpdate(cond.copy(textParam = connectedDevices.currentWifiSsid, label = connectedDevices.currentWifiSsid))
                        },
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Text("Use \"${connectedDevices.currentWifiSsid}\"")
                    }
                }

                OutlinedTextField(
                    value = cond.textParam,
                    onValueChange = { onUpdate(cond.copy(textParam = it)) },
                    label = { Text("Wi-Fi network SSID filter") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            ConditionType.MOBILE_DATA -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (cond.boolParam) "Mobile data ON" else "Mobile data OFF", color = colors.onSurfaceVariant)
                    Switch(checked = cond.boolParam, onCheckedChange = { onUpdate(cond.copy(boolParam = it)) })
                }

                if (connectedDevices.simCards.isNotEmpty()) {
                    Text("Active SIM cards detected:", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        connectedDevices.simCards.forEach { sim ->
                            val tag = "SIM ${sim.slotIndex + 1} (${sim.carrierName.ifBlank { sim.displayName }})"
                            val selected = cond.textParam == sim.subscriptionId.toString() || cond.textParam == tag
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(if (selected) glass.coralBg else colors.surfaceVariant)
                                    .bouncyClick { onUpdate(cond.copy(textParam = tag, label = tag)) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(tag, style = MaterialTheme.typography.labelSmall, color = if (selected) glass.coralFg else colors.onSurface)
                            }
                        }
                    }
                } else if (!connectedDevices.hasPhoneStatePerm) {
                    Text("Grant Phone/SIM permission in Settings to pick SIM 1 / SIM 2.", style = MaterialTheme.typography.labelSmall, color = glass.coralBg)
                }
            }

            ConditionType.ANDROID_AUTO_CONNECTED -> {
                val status = when {
                    connectedDevices.isAndroidAutoActive -> "Android Auto is currently ACTIVE"
                    connectedDevices.isAndroidAutoInstalled -> "Android Auto installed • Waiting for car connect"
                    else -> "Android Auto app not detected on this device"
                }
                Text(status, style = MaterialTheme.typography.labelSmall, color = glass.coralBg)
                Text(
                    "Tip: Pair this with Wait 2s → Play audio file (standalone) to avoid replacing your music player.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }

            ConditionType.APP_OPENED, ConditionType.GAME_PLAYED -> {
                OutlinedButton(onClick = onPickConditionApp, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Rounded.Apps, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (cond.textParam.isBlank()) "Choose installed app" else cond.label.ifBlank { cond.textParam })
                }
            }

            ConditionType.SPECIFIC_TIME -> {
                OutlinedButton(onClick = onPickStart, modifier = Modifier.fillMaxWidth()) {
                    Text("At ${TriggerMatcher.formatMinute(cond.startMinute)}")
                }
                DayOfWeekRow(cond, onUpdate)
            }

            ConditionType.TIME_PERIOD -> {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onPickStart, modifier = Modifier.weight(1f)) {
                        Text("From ${TriggerMatcher.formatMinute(cond.startMinute)}")
                    }
                    OutlinedButton(onClick = onPickEnd, modifier = Modifier.weight(1f)) {
                        Text("To ${TriggerMatcher.formatMinute(cond.endMinute)}")
                    }
                }
                DayOfWeekRow(cond, onUpdate)
            }

            ConditionType.BATTERY_BELOW, ConditionType.BATTERY_ABOVE -> {
                OutlinedTextField(
                    value = cond.intParam.toString(),
                    onValueChange = { raw ->
                        val num = raw.filter { it.isDigit() }.toIntOrNull() ?: 20
                        onUpdate(cond.copy(intParam = num.coerceIn(1, 100)))
                    },
                    label = { Text("Battery threshold (%)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            ConditionType.RINGER_MODE -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Silent", 1 to "Vibrate", 2 to "Normal").forEach { (m, label) ->
                        val selected = cond.intParam == m
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) colors.primary else colors.surfaceVariant)
                                .bouncyClick { onUpdate(cond.copy(intParam = m)) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(label, color = if (selected) colors.onPrimary else colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            ConditionType.WIFI_STATE, ConditionType.FLIGHT_MODE, ConditionType.POWER_SAVING,
            ConditionType.DARK_MODE, ConditionType.MOBILE_HOTSPOT, ConditionType.SCREEN_STATE -> {
                val (onLabel, offLabel) = when (cond.type) {
                    ConditionType.SCREEN_STATE -> "Screen unlocked" to "Screen locked"
                    else -> "Turned ON" to "Turned OFF"
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (cond.boolParam) onLabel else offLabel, color = colors.onSurfaceVariant)
                    Switch(checked = cond.boolParam, onCheckedChange = { onUpdate(cond.copy(boolParam = it)) })
                }
            }

            ConditionType.WIFI_STRENGTH -> {
                OutlinedTextField(
                    value = (if (cond.intParam in 1..4) cond.intParam else 2).toString(),
                    onValueChange = { raw ->
                        val bars = (raw.filter { it.isDigit() }.toIntOrNull() ?: 2).coerceIn(1, 4)
                        onUpdate(cond.copy(intParam = bars))
                    },
                    label = { Text("Minimum signal bars (1–4)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            ConditionType.PLACE -> {
                OutlinedTextField(
                    value = cond.textParam,
                    onValueChange = { onUpdate(cond.copy(textParam = it)) },
                    label = { Text("Location label or lat,lng") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Tip: Background GPS geofencing requires 'Allow all the time' location access.", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }

            ConditionType.NOTIFICATION_RECEIVED -> {
                val context = LocalContext.current
                val notifEnabled = com.pulseroutines.app.engine.DeviceControlHelper.isNotificationListenerEnabled(context)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (notifEnabled) androidx.compose.ui.graphics.Color(0xFF16A34A).copy(alpha = 0.14f) else colors.errorContainer)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (notifEnabled) "✓ Notification Access ON" else "⚠ Notification Access required",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (notifEnabled) androidx.compose.ui.graphics.Color(0xFF16A34A) else colors.error,
                        modifier = Modifier.weight(1f)
                    )
                    if (!notifEnabled) {
                        TextButton(onClick = { com.pulseroutines.app.engine.DeviceControlHelper.openNotificationListenerSettings(context) }) {
                            Text("Enable")
                        }
                    }
                }
                OutlinedTextField(
                    value = cond.textParam,
                    onValueChange = { onUpdate(cond.copy(textParam = it)) },
                    label = { Text("Keywords (comma-separated, e.g. SOS, WhatsApp, urgent)") },
                    singleLine = false,
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Case sensitive matching", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    Switch(
                        checked = cond.caseSensitive,
                        onCheckedChange = { onUpdate(cond.copy(caseSensitive = it)) }
                    )
                }
                Text(
                    "Triggers if ANY keyword above appears (leave blank to match all notifications).",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }

            ConditionType.NFC_TAGGED -> {
                OutlinedTextField(
                    value = cond.textParam,
                    onValueChange = { onUpdate(cond.copy(textParam = it)) },
                    label = { Text("NFC tag ID or name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            ConditionType.SMS_KEYWORD -> {
                val context = LocalContext.current
                var senderModeSpecific by remember(cond.trustedSenders.isNotEmpty()) {
                    mutableStateOf(cond.trustedSenders.isNotEmpty())
                }
                val contactPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickContact()
                ) { contactUri ->
                    if (contactUri != null) {
                        val number = runCatching {
                            val idCursor = context.contentResolver.query(
                                contactUri,
                                arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME),
                                null, null, null
                            )
                            var found = ""
                            idCursor?.use { cur ->
                                if (cur.moveToFirst()) {
                                    val contactId = cur.getString(0)
                                    val phoneCursor = context.contentResolver.query(
                                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                                        arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                                        "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                                        arrayOf(contactId),
                                        null
                                    )
                                    phoneCursor?.use { pc ->
                                        if (pc.moveToFirst()) found = pc.getString(0).orEmpty()
                                    }
                                }
                            }
                            found.trim()
                        }.getOrDefault("")
                        if (number.isNotBlank()) {
                            val updated = cond.trustedSenders + number
                            sendersDraft = updated.joinToString(", ")
                            senderModeSpecific = true
                            onUpdate(cond.copy(trustedSenders = updated))
                        }
                    }
                }
                val contactsPermLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) contactPicker.launch(null)
                }

                OutlinedTextField(
                    value = cond.textParam,
                    onValueChange = { onUpdate(cond.copy(textParam = it)) },
                    label = { Text("Keywords (comma-separated, e.g. FINDME, SOS, lost)") },
                    singleLine = false,
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Case sensitive matching", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    Switch(
                        checked = cond.caseSensitive,
                        onCheckedChange = { onUpdate(cond.copy(caseSensitive = it)) }
                    )
                }
                OutlinedTextField(
                    value = smsDraft,
                    onValueChange = {
                        smsDraft = it
                        if (it.isNotBlank()) {
                            val salt = CryptoVault.generateSaltBase64()
                            onUpdate(cond.copy(secretSalt = salt, secretHash = CryptoVault.hashSecret(it, salt)))
                        }
                    },
                    label = {
                        Text(
                            if (cond.secretHash.isBlank()) "Optional encrypted passphrase (fallback)"
                            else "Encrypted passphrase saved (type to replace)"
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Received from", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(false to "Any sender", true to "Specific contact / #").forEach { (specific, lbl) ->
                        val active = senderModeSpecific == specific
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) colors.primaryContainer else colors.background)
                                .border(1.dp, if (active) colors.primary else colors.outline, RoundedCornerShape(10.dp))
                                .bouncyClick {
                                    senderModeSpecific = specific
                                    if (!specific) {
                                        sendersDraft = ""
                                        onUpdate(cond.copy(trustedSenders = emptySet()))
                                    }
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelSmall, color = if (active) colors.primary else colors.onSurfaceVariant)
                        }
                    }
                }

                AnimatedVisibility(visible = senderModeSpecific) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = sendersDraft,
                            onValueChange = {
                                sendersDraft = it
                                val set = it.split(",").map { s -> s.trim() }.filter { s -> s.isNotEmpty() }.toSet()
                                onUpdate(cond.copy(trustedSenders = set))
                            },
                            label = { Text("Phone number(s), comma-separated") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.READ_CONTACTS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) contactPicker.launch(null)
                                else contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS)
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Contacts, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick from contacts")
                        }
                    }
                }
            }

            ConditionType.SAMSUNG_DEX, ConditionType.SMART_VIEW, ConditionType.LINK_TO_WINDOWS,
            ConditionType.MULTI_CONTROL, ConditionType.S_PEN_ACTION, ConditionType.BUTTON_ACTION -> {
                Text(
                    "Note: One UI exposes limited public APIs for ${cond.type.displayName}. You can still trigger this rule manually or pair it with other conditions.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }

            else -> Unit
        }
    }
}

@Composable
private fun DayOfWeekRow(
    cond: RoutineCondition,
    onUpdate: (RoutineCondition) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S").forEach { (d, label) ->
            val active = d in cond.daysOfWeek
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (active) colors.primary else colors.surfaceVariant)
                    .bouncyClick {
                        val updated = if (active) cond.daysOfWeek - d else cond.daysOfWeek + d
                        onUpdate(cond.copy(daysOfWeek = updated))
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) colors.onPrimary else colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ActionCard(
    index: Int,
    total: Int,
    action: RoutineAction,
    onUpdate: (RoutineAction) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    onPickAudio: () -> Unit,
    onPickApp: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.outline, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${index + 1}. ${action.type.displayName}",
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (index > 0) {
                IconButton(onClick = onMoveUp, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                }
            }
            if (index < total - 1) {
                IconButton(onClick = onMoveDown, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                }
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(26.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Remove action", tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
            }
        }

        if (action.type.needsOsNote != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = colors.primary, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(action.type.needsOsNote, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }
        }

        when (action.type) {
            ActionType.PLAY_AUDIO_STANDALONE -> {
                OutlinedButton(onClick = onPickAudio, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (action.uriString.isBlank()) "Pick audio file" else action.label)
                }
                Text(
                    "Playback duration (stops automatically; 0 = play full song)",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "Full song", 10 to "10s", 30 to "30s", 60 to "1m", 120 to "2m", 300 to "5m").forEach { (sec, lbl) ->
                        val active = action.durationSeconds == sec
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (active) colors.primary else colors.surfaceVariant)
                                .bouncyClick { onUpdate(action.copy(durationSeconds = sec)) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelSmall, color = if (active) colors.onPrimary else colors.onSurfaceVariant)
                        }
                    }
                }
                OutlinedTextField(
                    value = if (action.durationSeconds <= 0) "0" else action.durationSeconds.toString(),
                    onValueChange = { raw ->
                        val sec = (raw.filter { it.isDigit() }.toIntOrNull() ?: 0).coerceIn(0, 3600)
                        onUpdate(action.copy(durationSeconds = sec))
                    },
                    label = { Text("Custom seconds (0 = full song)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            ActionType.OPEN_APP -> {
                OutlinedButton(onClick = onPickApp, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Rounded.Apps, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (action.textValue.isBlank()) "Choose app" else action.label)
                }
            }

            ActionType.DELAY, ActionType.PLAY_SIREN -> {
                val presets = if (action.type == ActionType.DELAY) listOf(1, 2, 5, 10, 30) else listOf(15, 30, 60, 120, 180, 300)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { sec ->
                        val active = action.durationSeconds == sec
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (active) colors.primary else colors.surfaceVariant)
                                .bouncyClick { onUpdate(action.copy(durationSeconds = sec, label = "${action.type.displayName} (${sec}s)")) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(if (sec >= 60 && action.type == ActionType.PLAY_SIREN) "${sec / 60}m" else "${sec}s", style = MaterialTheme.typography.labelSmall, color = if (active) colors.onPrimary else colors.onSurfaceVariant)
                        }
                    }
                }
                OutlinedTextField(
                    value = action.durationSeconds.toString(),
                    onValueChange = { raw ->
                        val sec = (raw.filter { it.isDigit() }.toIntOrNull() ?: 1).coerceIn(1, 300)
                        onUpdate(action.copy(durationSeconds = sec))
                    },
                    label = { Text("Custom duration (seconds)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            ActionType.RECORD_AUDIO -> {
                Text("Recording duration", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 15, 30, 60, 120, 300).forEach { sec ->
                        val active = action.durationSeconds == sec
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (active) colors.primary else colors.surfaceVariant)
                                .bouncyClick { onUpdate(action.copy(durationSeconds = sec, label = "Record audio (${sec}s)")) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(if (sec >= 60) "${sec / 60}m" else "${sec}s", style = MaterialTheme.typography.labelSmall, color = if (active) colors.onPrimary else colors.onSurfaceVariant)
                        }
                    }
                }
                OutlinedTextField(
                    value = action.durationSeconds.toString(),
                    onValueChange = { raw ->
                        val sec = (raw.filter { it.isDigit() }.toIntOrNull() ?: 15).coerceIn(5, 300)
                        onUpdate(action.copy(durationSeconds = sec, label = "Record audio (${sec}s)"))
                    },
                    label = { Text("Custom audio duration (5–300 sec)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            ActionType.RECORD_VIDEO -> {
                val isFront = action.intValue == 1
                Text("Select camera lens", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Rear Camera", 1 to "Front Camera").forEach { (lens, label) ->
                        val active = action.intValue == lens
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) colors.primary else colors.surfaceVariant)
                                .bouncyClick {
                                    onUpdate(action.copy(intValue = lens, label = "Video ${action.durationSeconds}s ($label)"))
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) colors.onPrimary else colors.onSurfaceVariant)
                        }
                    }
                }
                Text("Video duration", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 10, 15, 30, 60, 120).forEach { sec ->
                        val active = action.durationSeconds == sec
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (active) colors.primary else colors.surfaceVariant)
                                .bouncyClick {
                                    val lensLabel = if (isFront) "Front" else "Rear"
                                    onUpdate(action.copy(durationSeconds = sec, label = "Video ${sec}s ($lensLabel Cam)"))
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(if (sec >= 60) "${sec / 60}m" else "${sec}s", style = MaterialTheme.typography.labelSmall, color = if (active) colors.onPrimary else colors.onSurfaceVariant)
                        }
                    }
                }
                OutlinedTextField(
                    value = action.durationSeconds.toString(),
                    onValueChange = { raw ->
                        val sec = (raw.filter { it.isDigit() }.toIntOrNull() ?: 15).coerceIn(3, 180)
                        val lensLabel = if (isFront) "Front" else "Rear"
                        onUpdate(action.copy(durationSeconds = sec, label = "Video ${sec}s ($lensLabel Cam)"))
                    },
                    label = { Text("Custom video duration (3–180 sec)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            ActionType.TAKE_PHOTO -> {
                Text("Select camera lens", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Rear Camera", 1 to "Front Camera").forEach { (lens, label) ->
                        val active = action.intValue == lens
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) colors.primary else colors.surfaceVariant)
                                .bouncyClick { onUpdate(action.copy(intValue = lens, label = "Photo ($label)")) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) colors.onPrimary else colors.onSurfaceVariant)
                        }
                    }
                }
            }

            ActionType.SET_VOLUME, ActionType.SET_BRIGHTNESS -> {
                OutlinedTextField(
                    value = action.intValue.toString(),
                    onValueChange = { raw ->
                        val pct = (raw.filter { it.isDigit() }.toIntOrNull() ?: 50).coerceIn(5, 100)
                        onUpdate(action.copy(intValue = pct))
                    },
                    label = { Text("Level (%)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            ActionType.SET_RINGER_MODE -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Silent", 1 to "Vibrate", 2 to "Normal").forEach { (m, label) ->
                        val selected = action.intValue == m
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) colors.primary else colors.surfaceVariant)
                                .bouncyClick { onUpdate(action.copy(intValue = m, label = label)) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(label, color = if (selected) colors.onPrimary else colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            ActionType.TOGGLE_FLASHLIGHT -> {
                val safeMode = if (action.intValue in 0..2) action.intValue else 2
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Off", 1 to "On", 2 to "Toggle (Flip)").forEach { (m, label) ->
                        val selected = safeMode == m
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) colors.primary else colors.surfaceVariant)
                                .bouncyClick { onUpdate(action.copy(intValue = m, label = "Flashlight $label")) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(label, color = if (selected) colors.onPrimary else colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            ActionType.TOGGLE_WIFI, ActionType.TOGGLE_MOBILE_DATA, ActionType.TOGGLE_LOCATION,
            ActionType.TOGGLE_BATTERY_SAVER, ActionType.TOGGLE_DND -> {
                val targetName = when (action.type) {
                    ActionType.TOGGLE_WIFI -> "Wi-Fi"
                    ActionType.TOGGLE_MOBILE_DATA -> "Mobile Data"
                    ActionType.TOGGLE_LOCATION -> "Location"
                    ActionType.TOGGLE_BATTERY_SAVER -> "Power Saving"
                    else -> "Do Not Disturb"
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(true to "Turn ON", false to "Turn OFF").forEach { (turnOn, label) ->
                        val selected = action.boolValue == turnOn
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) colors.primary else colors.surfaceVariant)
                                .bouncyClick {
                                    onUpdate(
                                        action.copy(
                                            boolValue = turnOn,
                                            label = "$targetName ${if (turnOn) "ON" else "OFF"}"
                                        )
                                    )
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) colors.onPrimary else colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            ActionType.SEND_LIVE_LOCATION -> {
                val ctx = LocalContext.current
                val hasSms = androidx.core.content.ContextCompat.checkSelfPermission(
                    ctx, android.Manifest.permission.SEND_SMS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                val hasLoc = androidx.core.content.ContextCompat.checkSelfPermission(
                    ctx, android.Manifest.permission.ACCESS_FINE_LOCATION
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                val gpsOn = com.pulseroutines.app.engine.DeviceControlHelper.isLocationServiceEnabled(ctx)
                val issues = buildList {
                    if (!hasSms) add("SEND_SMS permission missing")
                    if (!hasLoc) add("Location permission missing")
                    if (!gpsOn) add("Phone GPS/Location is OFF")
                }
                if (issues.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.errorContainer)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "⚠ ${issues.joinToString(" • ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.error
                        )
                    }
                }

                val safeMode = if (action.intValue in 0..2) action.intValue else LocationSmsResolver.MODE_PREDEFINED
                Text(
                    text = "Send location & details to:",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        LocationSmsResolver.MODE_PREDEFINED to "Predefined",
                        LocationSmsResolver.MODE_SENDER_REPLY to "SMS sender",
                        LocationSmsResolver.MODE_BOTH to "Both"
                    ).forEach { (mode, label) ->
                        val selected = safeMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) colors.primary else colors.surfaceVariant)
                                .bouncyClick {
                                    onUpdate(
                                        action.copy(
                                            intValue = mode,
                                            label = LocationSmsResolver.summarizeLabel(mode, action.textValue)
                                        )
                                    )
                                }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) colors.onPrimary else colors.onSurfaceVariant
                            )
                        }
                    }
                }

                if (safeMode != LocationSmsResolver.MODE_SENDER_REPLY) {
                    OutlinedTextField(
                        value = action.textValue,
                        onValueChange = { raw ->
                            onUpdate(
                                action.copy(
                                    intValue = safeMode,
                                    textValue = raw,
                                    label = LocationSmsResolver.summarizeLabel(safeMode, raw)
                                )
                            )
                        },
                        label = { Text("Recipient phone number(s)") },
                        placeholder = { Text("+919876543210, +919811122233") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Include battery % & timestamp", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    Switch(
                        checked = action.boolValue,
                        onCheckedChange = { onUpdate(action.copy(boolValue = it)) }
                    )
                }

                val hint = when (safeMode) {
                    LocationSmsResolver.MODE_PREDEFINED -> "Sends fresh GPS link (±accuracy) to every predefined number above."
                    LocationSmsResolver.MODE_SENDER_REPLY -> "Replies to whoever sent the secret SMS (falls back to Lost Mode phone on manual run)."
                    else -> "Sends to both your predefined number(s) and the SMS sender (no duplicates)."
                }
                Text(hint, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                Text(
                    "Tip: Keep Mobile Data & Location ON always so live GPS works immediately without ADB.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primary
                )
            }

            ActionType.SPEAK_TEXT, ActionType.SHOW_NOTIFICATION -> {
                OutlinedTextField(
                    value = action.textValue,
                    onValueChange = { onUpdate(action.copy(textValue = it)) },
                    label = { Text("Message text") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            else -> Unit
        }
    }
}

private data class PickerEntry<T>(
    val category: String,
    val title: String,
    val subtitle: String,
    val value: T
)

@Composable
private fun <T> CategorizedPickerDialog(
    title: String,
    items: List<PickerEntry<T>>,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val categories = remember(items) { listOf("All") + items.map { it.category }.distinct() }
    var selectedCategory by remember { mutableStateOf("All") }
    var query by remember { mutableStateOf("") }

    val filtered = remember(items, selectedCategory, query) {
        items.filter { entry ->
            (selectedCategory == "All" || entry.category == selectedCategory) &&
                (query.isBlank() || entry.title.contains(query, ignoreCase = true) || entry.subtitle.contains(query, ignoreCase = true))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text(title, color = colors.onSurface) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val active = cat == selectedCategory
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (active) colors.primary else colors.surfaceVariant)
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(cat, style = MaterialTheme.typography.labelSmall, color = if (active) colors.onPrimary else colors.onSurfaceVariant)
                        }
                    }
                }
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                    items(filtered) { entry ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(entry.value) }
                                .padding(vertical = 9.dp)
                        ) {
                            Text(entry.title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Text(entry.subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
