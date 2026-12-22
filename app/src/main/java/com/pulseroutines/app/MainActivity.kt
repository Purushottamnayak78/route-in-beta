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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulseroutines.app.domain.model.Routine
import com.pulseroutines.app.engine.DeviceControlHelper
import com.pulseroutines.app.ui.components.RoutineEditorSheet
import com.pulseroutines.app.ui.screens.LostModeScreen
import com.pulseroutines.app.ui.screens.RoutinesScreen
import com.pulseroutines.app.ui.screens.VaultSecurityScreen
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
    val colors = MaterialTheme.colorScheme
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val allItems by viewModel.routines.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val lostProfile by viewModel.lostProfile.collectAsStateWithLifecycle()
    val hasBackup by viewModel.hasWallpaperBackup.collectAsStateWithLifecycle()
    val recordings by viewModel.recordings.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isDeviceAdminActive.collectAsStateWithLifecycle()
    val toast by viewModel.toast.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf("routines") }
    var showEditor by remember { mutableStateOf(false) }
    var editorDefaultIsMode by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<Routine?>(null) }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { viewModel.refresh() }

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
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        permissionsLauncher.launch(perms.toTypedArray())
    }

    val modes = remember(allItems) { allItems.filter { it.isMode } }
    val routines = remember(allItems) { allItems.filter { !it.isMode } }

    Scaffold(
        containerColor = colors.background,
        bottomBar = {
            NavigationBar(
                containerColor = colors.surface,
                tonalElevation = 0.dp
            ) {
                NavigationBarItem(
                    selected = currentTab == "modes",
                    onClick = { currentTab = "modes" },
                    icon = { Icon(Icons.Rounded.Bedtime, contentDescription = "Modes") },
                    label = { Text("Modes") }
                )
                NavigationBarItem(
                    selected = currentTab == "routines",
                    onClick = { currentTab = "routines" },
                    icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = "Routines") },
                    label = { Text("Routines") }
                )
                NavigationBarItem(
                    selected = currentTab == "lost",
                    onClick = { currentTab = "lost" },
                    icon = { Icon(Icons.Rounded.PhoneAndroid, contentDescription = "Lost Mode") },
                    label = { Text("Lost Mode") }
                )
                NavigationBarItem(
                    selected = currentTab == "settings",
                    onClick = { currentTab = "settings" },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "oneUiTabs"
            ) { tab ->
                when (tab) {
                    "modes" -> RoutinesScreen(
                        isModesTab = true,
                        itemsList = modes,
                        hasWallpaperBackup = hasBackup,
                        onCreateNew = {
                            editorDefaultIsMode = true
                            editingItem = null
                            showEditor = true
                        },
                        onImportTemplate = { template ->
                            editorDefaultIsMode = true
                            editingItem = template.copy(id = 0L, isMode = true)
                            showEditor = true
                        },
                        onEdit = { item ->
                            editorDefaultIsMode = true
                            editingItem = item
                            showEditor = true
                        },
                        onToggle = viewModel::toggleRoutine,
                        onRunNow = viewModel::runRoutineNow,
                        onDelete = viewModel::deleteRoutine,
                        onStopAll = viewModel::stopAllAudioAndSiren,
                        onRestoreWallpaper = viewModel::restoreWallpaper
                    )

                    "routines" -> RoutinesScreen(
                        isModesTab = false,
                        itemsList = routines,
                        hasWallpaperBackup = hasBackup,
                        onCreateNew = {
                            editorDefaultIsMode = false
                            editingItem = null
                            showEditor = true
                        },
                        onImportTemplate = { template ->
                            editorDefaultIsMode = template.isMode
                            editingItem = template.copy(id = 0L)
                            showEditor = true
                        },
                        onEdit = { item ->
                            editorDefaultIsMode = false
                            editingItem = item
                            showEditor = true
                        },
                        onToggle = viewModel::toggleRoutine,
                        onRunNow = viewModel::runRoutineNow,
                        onDelete = viewModel::deleteRoutine,
                        onStopAll = viewModel::stopAllAudioAndSiren,
                        onRestoreWallpaper = viewModel::restoreWallpaper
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

                    "settings" -> VaultSecurityScreen(
                        themeMode = themeMode,
                        recordings = recordings,
                        logs = logs,
                        isDeviceAdminActive = isAdmin,
                        onSelectTheme = viewModel::setThemeMode,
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
                        onDeleteClip = viewModel::deleteVaultClip,
                        onClearLogs = viewModel::clearLogs
                    )
                }
            }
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
}
