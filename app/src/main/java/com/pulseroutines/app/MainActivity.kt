package com.pulseroutines.app

import android.Manifest
import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.view.Display
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulseroutines.app.domain.model.PerformanceMode
import com.pulseroutines.app.domain.model.Routine
import com.pulseroutines.app.domain.model.ScreenSpeedMode
import com.pulseroutines.app.domain.model.ScreenTransitionStyle
import com.pulseroutines.app.engine.DeviceControlHelper
import com.pulseroutines.app.ui.components.FloatingGlassNavBar
import com.pulseroutines.app.ui.components.FrostedBackdrop
import com.pulseroutines.app.ui.components.LocalMotionConfig
import com.pulseroutines.app.ui.components.MotionConfig
import com.pulseroutines.app.ui.components.ProfilePhotoEditorDialog
import com.pulseroutines.app.ui.components.RoutineEditorSheet
import com.pulseroutines.app.focusin.domain.BlockRule
import com.pulseroutines.app.focusin.protection.FocusPermissionHelper
import com.pulseroutines.app.ui.screens.DashboardScreen
import com.pulseroutines.app.ui.screens.DiscoveryScreen
import com.pulseroutines.app.ui.screens.FocusInScreen
import com.pulseroutines.app.ui.screens.FocusRuleEditorSheet
import com.pulseroutines.app.ui.screens.HistoryScreen
import com.pulseroutines.app.ui.screens.LostModeScreen
import com.pulseroutines.app.ui.screens.OnboardingScreen
import com.pulseroutines.app.ui.screens.RoutinesScreen
import com.pulseroutines.app.ui.screens.SettingsScreen
import com.pulseroutines.app.ui.screens.ThemeColorsScreen
import com.pulseroutines.app.ui.screens.UpdatesScreen
import com.pulseroutines.app.ui.state.MainViewModel
import com.pulseroutines.app.ui.theme.PulseRoutinesTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private val openSettingsFromNotif = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (intent?.getBooleanExtra("open_settings_update", false) == true) {
            openSettingsFromNotif.value = true
        }
        setContent {
            val settings by viewModel.appSettings.collectAsStateWithLifecycle()
            LaunchedEffect(settings.screenSpeed) {
                applyPreferredRefreshRate(this@MainActivity, settings.screenSpeed)
            }
            val baseDensity = LocalDensity.current
            val motionConfig = remember(settings.hapticsEnabled, settings.clickSoundEnabled, settings.performanceMode) {
                MotionConfig(
                    hapticsEnabled = settings.hapticsEnabled,
                    clickSoundEnabled = settings.clickSoundEnabled,
                    batterySaver = settings.performanceMode == PerformanceMode.BATTERY_SAVER
                )
            }
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = baseDensity.density,
                    fontScale = baseDensity.fontScale * settings.fontScale
                ),
                LocalMotionConfig provides motionConfig
            ) {
                PulseRoutinesTheme(
                    themeMode = settings.themeMode,
                    lightPreset = settings.lightPreset,
                    lightStyle = settings.lightStyle,
                    cardCornerStyle = settings.cardCornerStyle,
                    glowIntensity = settings.glowIntensity
                ) {
                    RouteInRoot(
                        viewModel = viewModel,
                        openSettingsTrigger = openSettingsFromNotif.value,
                        onConsumeSettingsTrigger = { openSettingsFromNotif.value = false }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra("open_settings_update", false)) {
            openSettingsFromNotif.value = true
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }
}

private fun applyPreferredRefreshRate(activity: Activity, speed: ScreenSpeedMode) {
    runCatching {
        val dm = activity.getSystemService(DisplayManager::class.java) ?: return
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) activity.display else dm.getDisplay(Display.DEFAULT_DISPLAY)
        display ?: return
        val params = activity.window.attributes
        params.preferredDisplayModeId = when (speed) {
            ScreenSpeedMode.AUTO -> 0
            ScreenSpeedMode.FASTEST -> display.supportedModes.maxByOrNull { it.refreshRate }?.modeId ?: 0
            ScreenSpeedMode.HZ_60 -> display.supportedModes.minByOrNull { kotlin.math.abs(it.refreshRate - 60f) }?.modeId ?: 0
        }
        activity.window.attributes = params
    }
}

private enum class OverlayRoute { NONE, SETTINGS, THEME_COLORS, HISTORY, UPDATES, DISCOVERY, LOST_MODE }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RouteInRoot(
    viewModel: MainViewModel,
    openSettingsTrigger: Boolean,
    onConsumeSettingsTrigger: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val settings by viewModel.appSettings.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val allItems by viewModel.routines.collectAsStateWithLifecycle()
    val focusRules by viewModel.focusRules.collectAsStateWithLifecycle()
    val focusAttempts by viewModel.focusAttempts.collectAsStateWithLifecycle()
    val focusBlockedToday by viewModel.focusBlockedToday.collectAsStateWithLifecycle()
    val focusProtectionStatus by viewModel.focusProtectionStatus.collectAsStateWithLifecycle()
    val screenTimeTodayMillis by viewModel.screenTimeTodayMillis.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val changeHistory by viewModel.changeHistory.collectAsStateWithLifecycle()
    val lostProfile by viewModel.lostProfile.collectAsStateWithLifecycle()
    val hasBackup by viewModel.hasWallpaperBackup.collectAsStateWithLifecycle()
    val recordings by viewModel.recordings.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val hardwareSensors by viewModel.hardwareSensors.collectAsStateWithLifecycle()
    val connectedDevices by viewModel.connectedDevices.collectAsStateWithLifecycle()
    val pendingAvatar by viewModel.pendingAvatarBitmap.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isDeviceAdminActive.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val allReleases by viewModel.allReleases.collectAsStateWithLifecycle()
    val loadingReleases by viewModel.loadingReleases.collectAsStateWithLifecycle()
    val checkingUpdate by viewModel.checkingUpdate.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val discoveryCatalog by viewModel.discoveryCatalog.collectAsStateWithLifecycle()
    val loadingDiscovery by viewModel.loadingDiscovery.collectAsStateWithLifecycle()
    val toast by viewModel.toast.collectAsStateWithLifecycle()

    // Unified 3-tab HorizontalPager: Home | Routines | Focus-in
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    var scrollSignal by remember { mutableFloatStateOf(0f) }
    var overlay by remember { mutableStateOf(OverlayRoute.NONE) }
    var forceOnboarding by remember { mutableStateOf(false) }

    var showEditor by remember { mutableStateOf(false) }
    var editorDefaultIsMode by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<Routine?>(null) }

    var showFocusEditor by remember { mutableStateOf(false) }
    var editingFocusRule by remember { mutableStateOf<BlockRule?>(null) }

    var liveNowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            liveNowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    LaunchedEffect(openSettingsTrigger) {
        if (openSettingsTrigger) {
            overlay = OverlayRoute.UPDATES
            viewModel.checkForUpdates()
            viewModel.refreshAllReleases()
            onConsumeSettingsTrigger()
        }
    }

    BackHandler(enabled = overlay != OverlayRoute.NONE) {
        overlay = when (overlay) {
            OverlayRoute.THEME_COLORS, OverlayRoute.HISTORY, OverlayRoute.UPDATES -> OverlayRoute.SETTINGS
            else -> OverlayRoute.NONE
        }
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { viewModel.refresh() }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.openAvatarEditor(uri)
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
            add(Manifest.permission.READ_PHONE_STATE)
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

    val launchDeviceAdmin: () -> Unit = {
        runCatching { context.startActivity(FocusPermissionHelper.deviceAdminIntent(context)) }
    }

    val permStatusMap = remember(connectedDevices, isAdmin) {
        fun isGranted(p: String): Boolean =
            ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED
        mapOf(
            "Notifications" to (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) isGranted(Manifest.permission.POST_NOTIFICATIONS) else true),
            "Bluetooth" to connectedDevices.hasBluetoothPerm,
            "Phone / SIMs" to connectedDevices.hasPhoneStatePerm,
            "Location" to connectedDevices.hasLocationPerm,
            "SMS" to isGranted(Manifest.permission.RECEIVE_SMS),
            "Microphone" to isGranted(Manifest.permission.RECORD_AUDIO),
            "Camera" to isGranted(Manifest.permission.CAMERA),
            "Activity / Sensors" to (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) isGranted(Manifest.permission.ACTIVITY_RECOGNITION) else true)
        )
    }

    if (!settings.onboardingCompleted || forceOnboarding) {
        OnboardingScreen(
            userProfile = userProfile,
            settings = settings,
            isDeviceAdminActive = isAdmin,
            permissionsGrantedMap = permStatusMap,
            onPickProfilePhoto = { photoPickerLauncher.launch(arrayOf("image/*")) },
            onSaveProfile = viewModel::saveUserProfile,
            onRequestAllPermissions = requestPermissions,
            onEnableDeviceAdmin = launchDeviceAdmin,
            onSelectTheme = viewModel::setThemeMode,
            onSelectPerformanceMode = viewModel::setPerformanceMode,
            onToggleHaptics = viewModel::setHapticsEnabled,
            onToggleClickSound = viewModel::setClickSoundEnabled,
            onComplete = {
                forceOnboarding = false
                viewModel.setOnboardingCompleted(true)
            }
        )
    } else {
        val batterySaver = settings.performanceMode == PerformanceMode.BATTERY_SAVER
        val effectiveTransition = if (batterySaver) ScreenTransitionStyle.NONE else settings.screenTransition

        FrostedBackdrop(parallaxFraction = pagerState.currentPage + pagerState.currentPageOffsetFraction) {
            AnimatedContent(
                targetState = overlay,
                transitionSpec = {
                    when (effectiveTransition) {
                        ScreenTransitionStyle.NONE -> fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                        ScreenTransitionStyle.FADE -> fadeIn(tween(200)) togetherWith fadeOut(tween(140))
                        ScreenTransitionStyle.SLIDE -> {
                            if (targetState.ordinal > initialState.ordinal) {
                                (slideInHorizontally(tween(260)) { it / 3 } + fadeIn(tween(180)))
                                    .togetherWith(fadeOut(tween(120)))
                            } else {
                                fadeIn(tween(180)).togetherWith(
                                    slideOutHorizontally(tween(220)) { it / 3 } + fadeOut(tween(140))
                                )
                            }
                        }
                    }
                },
                label = "overlayTransition"
            ) { route ->
                when (route) {
                    OverlayRoute.NONE -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            HorizontalPager(
                                state = pagerState,
                                beyondViewportPageCount = 1,
                                modifier = Modifier.fillMaxSize()
                            ) { page ->
                                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                                val pageModifier = if (batterySaver) {
                                    Modifier.fillMaxSize()
                                } else {
                                    Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            alpha = (1f - pageOffset * 0.22f).coerceIn(0.78f, 1f)
                                            val scale = (1f - pageOffset * 0.03f).coerceIn(0.95f, 1f)
                                            scaleX = scale
                                            scaleY = scale
                                        }
                                }

                                Box(modifier = pageModifier) {
                                    when (page) {
                                        0 -> DashboardScreen(
                                            profile = userProfile,
                                            routines = allItems,
                                            hardwareSensorCount = hardwareSensors.size,
                                            runLogCount = logs.size,
                                            hasWallpaperBackup = hasBackup,
                                            isDarkTheme = settings.themeMode == com.pulseroutines.app.domain.model.ThemeMode.DARK ||
                                                settings.themeMode == com.pulseroutines.app.domain.model.ThemeMode.BLACK ||
                                                (settings.themeMode == com.pulseroutines.app.domain.model.ThemeMode.SYSTEM &&
                                                    androidx.compose.foundation.isSystemInDarkTheme()),
                                            onToggleThemeMode = {
                                                val currentlyDark = settings.themeMode == com.pulseroutines.app.domain.model.ThemeMode.DARK ||
                                                    settings.themeMode == com.pulseroutines.app.domain.model.ThemeMode.BLACK
                                                viewModel.setThemeMode(
                                                    if (currentlyDark) com.pulseroutines.app.domain.model.ThemeMode.LIGHT
                                                    else com.pulseroutines.app.domain.model.ThemeMode.BLACK
                                                )
                                            },
                                            onCheckUpdate = {
                                                overlay = OverlayRoute.UPDATES
                                                viewModel.checkForUpdates()
                                                viewModel.refreshAllReleases()
                                            },
                                            focusRules = focusRules,
                                            focusBlockedToday = focusBlockedToday,
                                            focusScreenTimeMillis = screenTimeTodayMillis,
                                            focusProtectionStatus = focusProtectionStatus,
                                            onScrollChanged = { scrollSignal = it },
                                            onOpenSettings = { overlay = OverlayRoute.SETTINGS },
                                            onOpenRoutines = { scope.launch { pagerState.animateScrollToPage(1) } },
                                            onOpenFocusIn = { scope.launch { pagerState.animateScrollToPage(2) } },
                                            onOpenDiscovery = { overlay = OverlayRoute.DISCOVERY },
                                            onOpenHistory = { overlay = OverlayRoute.HISTORY },
                                            onOpenLostMode = { overlay = OverlayRoute.LOST_MODE },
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

                                        1 -> RoutinesScreen(
                                            allItems = allItems,
                                            onScrollChanged = { scrollSignal = it },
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
                                            onDelete = viewModel::deleteRoutine,
                                            onOpenDiscovery = { overlay = OverlayRoute.DISCOVERY }
                                        )

                                        else -> FocusInScreen(
                                            rules = focusRules,
                                            attempts = focusAttempts,
                                            blockedTodayCount = focusBlockedToday,
                                            screenTimeTodayMillis = screenTimeTodayMillis,
                                            protectionStatus = focusProtectionStatus,
                                            nowMillis = liveNowMs,
                                            onScrollChanged = { scrollSignal = it },
                                            onToggleRule = viewModel::toggleFocusRule,
                                            onEditRule = { rule ->
                                                editingFocusRule = rule
                                                showFocusEditor = true
                                            },
                                            onDeleteRule = viewModel::deleteFocusRule,
                                            onUseFiveMinBypass = viewModel::useFiveMinBypass,
                                            onCreateRule = {
                                                editingFocusRule = null
                                                showFocusEditor = true
                                            },
                                            onOpenDiscovery = { overlay = OverlayRoute.DISCOVERY },
                                            onOpenAccessibility = { runCatching { context.startActivity(FocusPermissionHelper.accessibilitySettingsIntent()) } },
                                            onOpenDeviceAdmin = launchDeviceAdmin,
                                            onOpenUsageAccess = { runCatching { context.startActivity(FocusPermissionHelper.usageAccessIntent()) } },
                                            onOpenOverlay = { runCatching { context.startActivity(FocusPermissionHelper.overlaySettingsIntent(context)) } }
                                        )
                                    }
                                }
                            }

                            FloatingGlassNavBar(
                                currentPage = pagerState.currentPage,
                                pagerOffsetFraction = pagerState.currentPageOffsetFraction,
                                scrollSignal = scrollSignal,
                                onSelectPage = { page ->
                                    scope.launch { pagerState.animateScrollToPage(page) }
                                },
                                onCreateClick = {
                                    if (pagerState.currentPage == 2) {
                                        editingFocusRule = null
                                        showFocusEditor = true
                                    } else {
                                        editorDefaultIsMode = false
                                        editingItem = null
                                        showEditor = true
                                    }
                                },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }

                    OverlayRoute.LOST_MODE -> LostModeScreen(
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

                    OverlayRoute.SETTINGS -> SettingsScreen(
                        settings = settings,
                        userProfile = userProfile,
                        hardwareSensors = hardwareSensors,
                        recordings = recordings,
                        isDeviceAdminActive = isAdmin,
                        isCheckingUpdate = checkingUpdate,
                        downloadProgress = downloadProgress,
                        changeHistoryCount = changeHistory.size,
                        onBack = { overlay = OverlayRoute.NONE },
                        onOpenThemeColors = { overlay = OverlayRoute.THEME_COLORS },
                        onOpenHistory = { overlay = OverlayRoute.HISTORY },
                        onOpenUpdates = { overlay = OverlayRoute.UPDATES },
                        pendingRuntimePermissionsCount = permStatusMap.values.count { !it },
                        onApplyWholeLook = viewModel::applyWholeLook,
                        onSelectFontScale = viewModel::setFontScale,
                        onToggleHaptics = viewModel::setHapticsEnabled,
                        onToggleClickSound = viewModel::setClickSoundEnabled,
                        onSelectPerformanceMode = viewModel::setPerformanceMode,
                        onSelectScreenSpeed = viewModel::setScreenSpeed,
                        onToggleAutoUpdate = viewModel::setAutoCheckUpdatesEnabled,
                        onPickProfilePhoto = { photoPickerLauncher.launch(arrayOf("image/*")) },
                        onSaveProfile = viewModel::saveUserProfile,
                        onReplayOnboarding = {
                            overlay = OverlayRoute.NONE
                            forceOnboarding = true
                        },
                        onCheckUpdate = viewModel::checkForUpdates,
                        onExportBackup = {
                            exportBackupLauncher.launch("RouteIn-backup.json")
                        },
                        onImportBackup = {
                            importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        onOpenLostMode = { overlay = OverlayRoute.LOST_MODE },
                        onRequestPermissions = requestPermissions,
                        onEnableDeviceAdmin = launchDeviceAdmin,
                        onPlayClip = viewModel::playVaultClip,
                        onDeleteClip = viewModel::deleteVaultClip
                    )

                    OverlayRoute.THEME_COLORS -> ThemeColorsScreen(
                        settings = settings,
                        onBack = { overlay = OverlayRoute.SETTINGS },
                        onSelectTheme = viewModel::setThemeMode,
                        onSelectTransition = viewModel::setScreenTransition,
                        onToggleReduceMotion = { reduce ->
                            viewModel.setPerformanceMode(
                                if (reduce) PerformanceMode.BATTERY_SAVER else PerformanceMode.PERFORMANCE
                            )
                        },
                        onSelectLightPreset = viewModel::setLightPreset,
                        onSelectLightStyle = viewModel::setLightStyle,
                        onSelectCardCorner = viewModel::setCardCornerStyle,
                        onGlowIntensityChange = viewModel::setGlowIntensity
                    )

                    OverlayRoute.HISTORY -> HistoryScreen(
                        changeHistory = changeHistory,
                        executionLogs = logs,
                        onBack = { overlay = OverlayRoute.SETTINGS },
                        onUndoChange = viewModel::undoChange,
                        onClearChanges = viewModel::clearChangeHistory,
                        onClearExecutions = viewModel::clearLogs
                    )

                    OverlayRoute.UPDATES -> UpdatesScreen(
                        settings = settings,
                        latestUpdate = updateState,
                        releases = allReleases,
                        isChecking = checkingUpdate,
                        isLoadingReleases = loadingReleases,
                        downloadState = downloadState,
                        onBack = { overlay = OverlayRoute.SETTINGS },
                        onCheckUpdates = viewModel::checkForUpdates,
                        onRefreshReleases = viewModel::refreshAllReleases,
                        onToggleAutoUpdate = viewModel::setAutoCheckUpdatesEnabled,
                        onInstallRelease = viewModel::installUpdate,
                        onCancelDownload = viewModel::cancelUpdateDownload
                    )

                    OverlayRoute.DISCOVERY -> DiscoveryScreen(
                        catalog = discoveryCatalog,
                        isLoading = loadingDiscovery,
                        existingRoutineNames = allItems.map { it.name.lowercase() }.toSet(),
                        existingFocusNames = focusRules.map { it.name.lowercase() }.toSet(),
                        onBack = { overlay = OverlayRoute.NONE },
                        onRefresh = viewModel::refreshDiscovery,
                        onEnableRoutine = viewModel::enableDiscoveryRoutine,
                        onEnableFocusSchedule = viewModel::enableDiscoveryFocusSchedule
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
            connectedDevices = connectedDevices,
            existingModes = allItems.filter { it.isMode },
            onRefreshDevices = viewModel::refreshConnectedDevices,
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

    if (showFocusEditor) {
        FocusRuleEditorSheet(
            initial = editingFocusRule,
            installedApps = installedApps,
            onDismiss = {
                showFocusEditor = false
                editingFocusRule = null
            },
            onSave = { rule ->
                viewModel.saveFocusRule(rule) {
                    showFocusEditor = false
                    editingFocusRule = null
                }
            }
        )
    }

    pendingAvatar?.let { bmp ->
        ProfilePhotoEditorDialog(
            sourceBitmap = bmp,
            onDismiss = viewModel::dismissAvatarEditor,
            onApply = viewModel::applyEditedAvatar
        )
    }

    updateState?.takeIf { it.isUpdateAvailable && overlay != OverlayRoute.UPDATES }?.let { info ->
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
                Button(onClick = {
                    overlay = OverlayRoute.UPDATES
                    viewModel.installUpdate(info)
                }) {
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
