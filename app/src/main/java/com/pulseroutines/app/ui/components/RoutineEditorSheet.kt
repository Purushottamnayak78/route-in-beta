package com.pulseroutines.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulseroutines.app.domain.model.ActionType
import com.pulseroutines.app.domain.model.Routine
import com.pulseroutines.app.domain.model.RoutineAction
import com.pulseroutines.app.domain.model.TriggerType
import com.pulseroutines.app.security.CryptoVault
import com.pulseroutines.app.ui.theme.AmberAccent
import com.pulseroutines.app.ui.theme.AmberContainer
import com.pulseroutines.app.ui.theme.CardBorder
import com.pulseroutines.app.ui.theme.CoralAlert
import com.pulseroutines.app.ui.theme.ObsidianBg
import com.pulseroutines.app.ui.theme.ObsidianSurface
import com.pulseroutines.app.ui.theme.ObsidianSurfaceHigh
import com.pulseroutines.app.ui.theme.TealAccent
import com.pulseroutines.app.ui.theme.TextMuted
import com.pulseroutines.app.ui.theme.TextPrimary
import com.pulseroutines.app.ui.theme.TextSecondary
import com.pulseroutines.app.ui.theme.VioletAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineEditorSheet(
    initial: Routine?,
    onDismiss: () -> Unit,
    onSave: (Routine) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf(initial?.name ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var triggerType by remember {
        mutableStateOf(initial?.triggerType ?: TriggerType.ANDROID_AUTO_CONNECTED)
    }
    var triggerParam by remember { mutableStateOf(initial?.triggerParam ?: "") }
    var newSmsPassphrase by remember { mutableStateOf("") }
    var trustedSendersText by remember {
        mutableStateOf(initial?.trustedSenders?.joinToString(", ").orEmpty())
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val actions = remember {
        mutableStateListOf<RoutineAction>().apply {
            if (initial != null) {
                addAll(initial.actions)
            } else {
                add(RoutineAction(ActionType.DELAY, durationSeconds = 2, label = "Wait 2 sec"))
                add(
                    RoutineAction(
                        ActionType.PLAY_AUDIO_STANDALONE,
                        durationSeconds = 0,
                        label = "Pick audio file"
                    )
                )
            }
        }
    }

    var pickingAudioForIndex by remember { mutableIntStateOf(-1) }
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null && pickingAudioForIndex in actions.indices) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "Selected audio"
            val old = actions[pickingAudioForIndex]
            actions[pickingAudioForIndex] = old.copy(
                uriString = uri.toString(),
                label = displayName.take(28)
            )
        }
        pickingAudioForIndex = -1
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = if (initial == null) "Create Routine" else "Edit Routine",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Chain IF trigger → optional wait → THEN actions.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorMessage = null
                },
                label = { Text("Routine Name") },
                placeholder = { Text("e.g., Car Welcome Audio") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TealAccent,
                    unfocusedBorderColor = CardBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text("IF (TRIGGER)", style = MaterialTheme.typography.labelSmall, color = TealAccent)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TriggerType.entries.forEach { type ->
                    val selected = triggerType == type
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) TealAccent else ObsidianSurfaceHigh)
                            .border(1.dp, if (selected) TealAccent else CardBorder, RoundedCornerShape(12.dp))
                            .clickable { triggerType = type }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = type.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) ObsidianBg else TextSecondary
                        )
                    }
                }
            }

            if (triggerType == TriggerType.BLUETOOTH_CONNECTED) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = triggerParam,
                    onValueChange = { triggerParam = it },
                    label = { Text("Bluetooth Device Name Filter (optional)") },
                    placeholder = { Text("e.g., Hyundai, Suzuki, Car Audio") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (triggerType == TriggerType.SMS_KEYWORD) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianSurfaceHigh)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = TealAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (initial?.triggerSecretHash?.isNotBlank() == true) {
                            "Secret passphrase is stored securely as salted SHA-256 hash. Enter below only to change it."
                        } else {
                            "Passphrase is hashed with salted SHA-256 — never stored in plain text."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = newSmsPassphrase,
                    onValueChange = {
                        newSmsPassphrase = it
                        errorMessage = null
                    },
                    label = { Text("Secret SMS Trigger Passphrase") },
                    placeholder = { Text("e.g., FINDMYPHONE99") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = trustedSendersText,
                    onValueChange = { trustedSendersText = it },
                    label = { Text("Trusted Sender Numbers (comma-separated, optional)") },
                    placeholder = { Text("e.g., +919876543210, +919811122233") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                "THEN (ACTION CHAIN • ${actions.size})",
                style = MaterialTheme.typography.labelSmall,
                color = VioletAccent
            )
            Spacer(modifier = Modifier.height(8.dp))

            actions.forEachIndexed { index, action ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ObsidianBg)
                        .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${index + 1}. ${action.type.displayName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { actions.removeAt(index) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = TextMuted)
                        }
                    }

                    Text(
                        text = action.type.shortDescription,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )

                    if (action.type.needsOsNote != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(AmberContainer)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Info,
                                contentDescription = null,
                                tint = AmberAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = action.type.needsOsNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberAccent
                            )
                        }
                    }

                    when (action.type) {
                        ActionType.PLAY_AUDIO_STANDALONE -> {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    pickingAudioForIndex = index
                                    audioPicker.launch(arrayOf("audio/*"))
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = TealAccent)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (action.uriString.isBlank()) "Pick Audio File" else action.label,
                                    color = TealAccent
                                )
                            }
                        }

                        ActionType.DELAY, ActionType.PLAY_SIREN, ActionType.RECORD_AUDIO, ActionType.RECORD_VIDEO -> {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = action.durationSeconds.toString(),
                                onValueChange = { raw ->
                                    val num = raw.filter { it.isDigit() }.toIntOrNull() ?: 1
                                    actions[index] = action.copy(
                                        durationSeconds = num.coerceIn(1, 300),
                                        label = when (action.type) {
                                            ActionType.DELAY -> "Wait ${num}s"
                                            ActionType.PLAY_SIREN -> "Siren ${num}s"
                                            ActionType.RECORD_AUDIO -> "Rec ${num}s"
                                            else -> "Video ${num}s"
                                        }
                                    )
                                },
                                label = { Text("Duration (seconds)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        ActionType.SPEAK_TEXT, ActionType.SHOW_NOTIFICATION -> {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = action.textValue,
                                onValueChange = { actions[index] = action.copy(textValue = it) },
                                label = { Text("Message Text") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        else -> Unit
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("ADD ACTION", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionType.entries.forEach { type ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianSurfaceHigh)
                            .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                val defaultSec = when (type) {
                                    ActionType.DELAY -> 2
                                    ActionType.PLAY_SIREN -> 120
                                    ActionType.RECORD_AUDIO -> 30
                                    ActionType.RECORD_VIDEO -> 20
                                    else -> 0
                                }
                                actions.add(
                                    RoutineAction(
                                        type = type,
                                        durationSeconds = defaultSec,
                                        label = type.displayName
                                    )
                                )
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = TealAccent, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(type.displayName, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }
                }
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(errorMessage.orEmpty(), color = CoralAlert, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isBlank()) {
                        errorMessage = "Please enter a routine name."
                        return@Button
                    }
                    if (actions.isEmpty()) {
                        errorMessage = "Add at least one action."
                        return@Button
                    }

                    val existingSalt = initial?.triggerSecretSalt.orEmpty()
                    val existingHash = initial?.triggerSecretHash.orEmpty()
                    val (finalSalt, finalHash) = if (triggerType == TriggerType.SMS_KEYWORD) {
                        if (newSmsPassphrase.isNotBlank()) {
                            val s = CryptoVault.generateSaltBase64()
                            s to CryptoVault.hashSecret(newSmsPassphrase, s)
                        } else {
                            existingSalt to existingHash
                        }
                    } else {
                        "" to ""
                    }

                    val trusted = trustedSendersText
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .toSet()

                    val saved = Routine(
                        id = initial?.id ?: 0L,
                        name = trimmedName,
                        description = description.ifBlank {
                            "IF ${triggerType.displayName} → ${actions.size} action${if (actions.size == 1) "" else "s"}"
                        },
                        iconKey = initial?.iconKey ?: "car",
                        isEnabled = initial?.isEnabled ?: true,
                        triggerType = triggerType,
                        triggerParam = triggerParam.trim(),
                        triggerSecretSalt = finalSalt,
                        triggerSecretHash = finalHash,
                        trustedSenders = trusted,
                        cooldownSeconds = initial?.cooldownSeconds ?: 30,
                        actions = actions.toList(),
                        lastTriggeredMillis = initial?.lastTriggeredMillis ?: 0L,
                        createdAtMillis = initial?.createdAtMillis ?: System.currentTimeMillis()
                    )
                    onSave(saved)
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TealAccent,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = if (initial == null) "Save Routine" else "Update Routine",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
