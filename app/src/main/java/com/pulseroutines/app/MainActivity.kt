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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.pulseroutines.app.ui.theme.CardBorder
import com.pulseroutines.app.ui.theme.ObsidianSurface
import com.pulseroutines.app.ui.theme.ObsidianSurfaceHigh
import com.pulseroutines.app.ui.theme.PulseRoutinesTheme
import com.pulseroutines.app.ui.theme.TealAccent
import com.pulseroutines.app.ui.theme.TextMuted

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PulseRoutinesTheme {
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
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val lostProfile by viewModel.lostProfile.collectAsStateWithLifecycle()
    val hasBackup by viewModel.hasWallpaperBackup.collectAsStateWithLifecycle()
    val recordings by viewModel.recordings.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isDeviceAdminActive.collectAsStateWithLifecycle()
    val toast by viewModel.toast.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf("routines") }
    var showEditor by remember { mutableStateOf(false) }
    var editingRoutine by remember { mutableStateOf<Routine?>(null) }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refresh()
    }

    LaunchedEffect(toast) {
        val msg = toast ?: return@LaunchedEffect
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        viewModel.clearToast()
    }

    val requestAllRuntimePermissions: () -> Unit = {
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

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = currentTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "pulseTabs"
        ) { tab ->
            when (tab) {
                "routines" -> RoutinesScreen(
                    routines = routines,
                    hasWallpaperBackup = hasBackup,
                    onCreateNew = {
                        editingRoutine = null
                        showEditor = true
                    },
                    onEdit = { routine ->
                        editingRoutine = routine
                        showEditor = true
                    },
                    onToggle = { id, enabled -> viewModel.toggleRoutine(id, enabled) },
                    onRunNow = { routine -> viewModel.runRoutineNow(routine) },
                    onDelete = { routine -> viewModel.deleteRoutine(routine) },
                    onStopAll = { viewModel.stopAllAudioAndSiren() },
                    onRestoreWallpaper = { viewModel.restoreWallpaper() }
                )

                "lost" -> LostModeScreen(
                    profile = lostProfile,
                    hasWallpaperBackup = hasBackup,
                    onSaveProfile = { viewModel.saveLostProfile(it) },
                    onApplyWallpaper = { viewModel.applyTestWallpaper(it) },
                    onRestoreWallpaper = { viewModel.restoreWallpaper() },
                    onTestSiren = { viewModel.testShortSiren() },
                    onStopSiren = { viewModel.stopAllAudioAndSiren() },
                    onPreviewLostScreen = { context.startActivity(LostModeActivity.createIntent(context)) }
                )

                "vault" -> VaultSecurityScreen(
                    recordings = recordings,
                    logs = logs,
                    isDeviceAdminActive = isAdmin,
                    onRequestPermissions = requestAllRuntimePermissions,
                    onEnableDeviceAdmin = {
                        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                            putExtra(
                                DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                                DeviceControlHelper.deviceAdminComponent(context)
                            )
                            putExtra(
                                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                                "Used solely so Lost Mode routines can lock your screen immediately."
                            )
                        }
                        runCatching { context.startActivity(intent) }
                    },
                    onPlayClip = { viewModel.playVaultClip(it) },
                    onDeleteClip = { viewModel.deleteVaultClip(it) },
                    onClearLogs = { viewModel.clearLogs() }
                )
            }
        }

        // Floating pill bottom bar
        val tabs = listOf(
            Triple("routines", "Routines", Icons.Rounded.AutoAwesome),
            Triple("lost", "Lost Mode", Icons.Rounded.PhoneAndroid),
            Triple("vault", "Vault", Icons.Rounded.Lock)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(ObsidianSurface.copy(alpha = 0.96f))
                    .border(1.dp, CardBorder, RoundedCornerShape(26.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                tabs.forEach { (id, label, icon) ->
                    val selected = currentTab == id
                    val tint by animateColorAsState(
                        if (selected) TealAccent else TextMuted,
                        label = "tabTint"
                    )
                    val bg by animateColorAsState(
                        if (selected) ObsidianSurfaceHigh else Color.Transparent,
                        label = "tabBg"
                    )
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(bg)
                            .clickable { currentTab = id }
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
                        Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
                    }
                }
            }
        }
    }

    if (showEditor) {
        RoutineEditorSheet(
            initial = editingRoutine,
            onDismiss = {
                showEditor = false
                editingRoutine = null
            },
            onSave = { routine ->
                viewModel.saveRoutine(routine) {
                    showEditor = false
                    editingRoutine = null
                }
            }
        )
    }
}
