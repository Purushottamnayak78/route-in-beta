package com.pulseroutines.app

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulseroutines.app.domain.model.Routine
import com.pulseroutines.app.engine.DeviceControlHelper
import com.pulseroutines.app.ui.components.FloatingGlassNavBar
import com.pulseroutines.app.ui.components.FrostedBackdrop
import com.pulseroutines.app.ui.components.RoutineEditorSheet
import com.pulseroutines.app.ui.screens.DashboardScreen
import com.pulseroutines.app.ui.screens.HistoryScreen
import com.pulseroutines.app.ui.screens.LostModeScreen
import com.pulseroutines.app.ui.screens.RoutinesScreen
import com.pulseroutines.app.ui.screens.SettingsScreen
import com.pulseroutines.app.ui.state.MainViewModel
import com.pulseroutines.app.ui.theme.PulseRoutinesTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            PulseRoutinesTheme(themeMode = themeMode) {
                PulseRoutinesRoot(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }
}

@Composable
private fun PulseRoutinesRoot(viewModel: MainViewModel) {
    val context = LocalContext.current
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val allItems by viewModel.routines.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val changeHistory by viewModel.changeHistory.collectAsStateWithLifecycle()
    val lostProfile by viewModel.lostProfile.collectAsStateWithLifecycle()
    val hasBackup by viewModel.hasWallpaperBackup.collectAsStateWithLifecycle()
    val recordings by viewModel.recordings.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val hardwareSensors by viewModel.hardwareSensors.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isDeviceAdminActive.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val checkingUpdate by viewModel.checkingUpdate.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val toast by viewModel.toast.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf("home") }
    var showLostModeScreen by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var editorDefaultIsMode by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<Routine?>(null) }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { viewModel.refresh() }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.updateProfilePhoto(uri)
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackupToUri(uri)
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importBackupFromUri(uri, replaceExisting = false)
    }

    LaunchedEffect(toast) {
        val msg = toast ?: return@LaunchedEffect
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        viewModel.clearToast()
    }

    val requestPermissions: () -> Unit = {
        val perms = buildList {
            add(Manifest.permission.RECEIVE_SMS)
            add(Manifest.permission.SEND_SMS)
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            add(Manifest.permission.RECORD_AUDIO)
            add(Manifest.permission.CAMERA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(Manifest.permission.ACTIVITY_RECOGNITION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        permissionsLauncher.launch(perms.toTypedArray())
    }

    FrostedBackdrop {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = if (showLostModeScreen) "lost" else currentTab,
                transitionSpec = {
                    (fadeIn(tween(220)) + scaleIn(initialScale = 0.98f, animationSpec = tween(220)))
                        .togetherWith(fadeOut(tween(150)))
                },
                label = "frostedTabs"
            ) { tab ->
                when (tab) {
                    "home" -> DashboardScreen(
                        profile = userProfile,
                        routines = allItems,
                        hardwareSensorCount = hardwareSensors.size,
                        runLogCount = logs.size,
                        hasWallpaperBackup = hasBackup,
                        onOpenProfile = { currentTab = "settings" },
                        onOpenRoutines = { currentTab = "routines" },
                        onOpenHistory = { currentTab = "history" },
                        onOpenLostMode = { showLostModeScreen = true },
                        onStopAll = viewModel::stopAllAudioAndSiren,
                        onRestoreWallpaper = viewModel::restoreWallpaper,
                        onToggleRoutine = viewModel::toggleRoutine,
                        onRunNow = viewModel::runRoutineNow,
                        onEditRoutine = { item ->
                            editorDefaultIsMode = item.isMode
                            editingItem = item
                            showEditor = true
                        }
                    )

                    "routines" -> RoutinesScreen(
                        allItems = allItems,
                        onCreateNew = { isMode ->
                            editorDefaultIsMode = isMode
                            editingItem = null
                            showEditor = true
                        },
                        onImportTemplate = { template ->
                            editorDefaultIsMode = template.isMode
                            editingItem = template.copy(id = 0L)
                            showEditor = true
                        },
                        onEdit = { item ->
                            editorDefaultIsMode = item.isMode
                            editingItem = item
                            showEditor = true
                        },
                        onToggle = viewModel::toggleRoutine,
                        onRunNow = viewModel::runRoutineNow,
                        onDelete = viewModel::deleteRoutine
                    )

                    "history" -> HistoryScreen(
                        changeHistory = changeHistory,
                        executionLogs = logs,
                        onUndoChange = viewModel::undoChange,
                        onClearChanges = viewModel::clearChangeHistory,
                        onClearExecutions = viewModel::clearLogs
                    )

                    "lost" -> LostModeScreen(
                        profile = lostProfile,
                        hasWallpaperBackup = hasBackup,
                        onSaveProfile = viewModel::saveLostProfile,
                        onApplyWallpaper = viewModel::applyTestWallpaper,
                        onRestoreWallpaper = viewModel::restoreWallpaper,
                        onTestSiren = viewModel::testShortSiren,
                        onStopSiren = viewModel::stopAllAudioAndSiren,
                        onPreviewLostScreen = {
                            context.startActivity(LostModeActivity.createIntent(context))
                        }
                    )

                    "settings" -> SettingsScreen(
                        themeMode = themeMode,
                        userProfile = userProfile,
                        hardwareSensors = hardwareSensors,
                        recordings = recordings,
                        isDeviceAdminActive = isAdmin,
                        isCheckingUpdate = checkingUpdate,
                        downloadProgress = downloadProgress,
                        onSelectTheme = viewModel::setThemeMode,
                        onPickProfilePhoto = { photoPickerLauncher.launch(arrayOf("image/*")) },
                        onSaveProfile = viewModel::saveUserProfile,
                        onCheckUpdate = viewModel::checkForUpdates,
                        onExportBackup = {
                            exportBackupLauncher.launch("PulseRoutines-backup.json")
                        },
                        onImportBackup = {
                            importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        onOpenLostMode = { showLostModeScreen = true },
                        onRequestPermissions = requestPermissions,
                        onEnableDeviceAdmin = {
                            val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                                putExtra(
                                    DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                                    DeviceControlHelper.deviceAdminComponent(context)
                                )
                                putExtra(
                                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                                    "Allows Lost Mode routines to lock the screen immediately."
                                )
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        onPlayClip = viewModel::playVaultClip,
                        onDeleteClip = viewModel::deleteVaultClip
                    )
                }
            }

            FloatingGlassNavBar(
                currentTab = if (showLostModeScreen) "home" else currentTab,
                onSelectTab = { tab ->
                    showLostModeScreen = false
                    currentTab = tab
                },
                onCreateClick = {
                    showLostModeScreen = false
                    editorDefaultIsMode = false
                    editingItem = null
                    showEditor = true
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (showEditor) {
        RoutineEditorSheet(
            initial = editingItem,
            defaultIsMode = editorDefaultIsMode,
            installedApps = installedApps,
            onDismiss = {
                showEditor = false
                editingItem = null
            },
            onSave = { item ->
                viewModel.saveRoutine(item) {
                    showEditor = false
                    editingItem = null
                }
            }
        )
    }

    // In-app GitHub Release update dialog
    updateState?.takeIf { it.isUpdateAvailable }?.let { info ->
        AlertDialog(
            onDismissRequest = viewModel::dismissUpdateDialog,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Update available: ${info.latestTag}") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    val mb = info.apkSizeBytes / (1024f * 1024f)
                    Text(
                        text = "${info.title} • ${"%.1f".format(mb)} MB",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(info.changelog, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.installUpdate(info) }) {
                    Text("Download & Install")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissUpdateDialog) {
                    Text("Later")
                }
            }
        )
    }
}
