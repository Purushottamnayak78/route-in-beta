package com.pulseroutines.app.ui.state

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pulseroutines.app.BuildConfig
import com.pulseroutines.app.PulseRoutinesApp
import com.pulseroutines.app.data.local.ChangeHistoryEntity
import com.pulseroutines.app.data.local.ExecutionLogEntity
import com.pulseroutines.app.domain.model.AppSettingsPrefs
import com.pulseroutines.app.domain.model.CardCornerStyle
import com.pulseroutines.app.domain.model.ConnectedDevicesState
import com.pulseroutines.app.domain.model.HardwareSensorInfo
import com.pulseroutines.app.domain.model.InstalledAppRef
import com.pulseroutines.app.domain.model.LightPreset
import com.pulseroutines.app.domain.model.LightRenderStyle
import com.pulseroutines.app.domain.model.LostModeProfile
import com.pulseroutines.app.domain.model.PerformanceMode
import com.pulseroutines.app.domain.model.Routine
import com.pulseroutines.app.domain.model.ScreenSpeedMode
import com.pulseroutines.app.domain.model.ScreenTransitionStyle
import com.pulseroutines.app.domain.model.ThemeMode
import com.pulseroutines.app.domain.model.UserProfile
import com.pulseroutines.app.domain.model.VaultRecording
import com.pulseroutines.app.engine.AutoUpdateJobService
import com.pulseroutines.app.engine.DeviceControlHelper
import com.pulseroutines.app.engine.DeviceDiscoveryHelper
import com.pulseroutines.app.engine.DiscoveryCatalog
import com.pulseroutines.app.engine.DiscoveryCatalogRepository
import com.pulseroutines.app.engine.DiscoveryFocusTemplate
import com.pulseroutines.app.engine.DiscoveryRoutineTemplate
import com.pulseroutines.app.engine.GitHubUpdater
import com.pulseroutines.app.engine.ImageCropHelper
import com.pulseroutines.app.engine.MediaVaultRecorder
import com.pulseroutines.app.engine.ReleaseUpdateInfo
import com.pulseroutines.app.engine.RoutineBackupCodec
import com.pulseroutines.app.engine.RoutineExecutorService
import com.pulseroutines.app.engine.SensorMonitorService
import com.pulseroutines.app.engine.SirenGenerator
import com.pulseroutines.app.engine.StandaloneAudioPlayer
import com.pulseroutines.app.engine.UpdateDownloadState
import com.pulseroutines.app.engine.WallpaperHelper
import com.pulseroutines.app.focusin.data.BlockAttemptEntity
import com.pulseroutines.app.focusin.domain.BlockRule
import com.pulseroutines.app.focusin.domain.FocusProtectionStatus
import com.pulseroutines.app.focusin.domain.RuleMutationResult
import com.pulseroutines.app.focusin.domain.ScheduleTimeEvaluator
import com.pulseroutines.app.focusin.protection.FocusMonitorService
import com.pulseroutines.app.focusin.protection.FocusPermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as PulseRoutinesApp
    private val repository = app.routineRepository
    private val vaultPrefs = app.vaultPreferences
    private val focusRepo = app.focusRepository

    val themeMode: StateFlow<ThemeMode> = vaultPrefs.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.BLACK)

    val appSettings: StateFlow<AppSettingsPrefs> = vaultPrefs.appSettingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettingsPrefs())

    val userProfile: StateFlow<UserProfile> = vaultPrefs.userProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserProfile())

    val routines: StateFlow<List<Routine>> = repository.routinesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val focusRules: StateFlow<List<BlockRule>> = focusRepo.rulesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val focusAttempts: StateFlow<List<BlockAttemptEntity>> = focusRepo.recentAttemptsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val focusBlockedToday: StateFlow<Int> = focusRepo.observeBlockedCountToday(System.currentTimeMillis())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _focusProtectionStatus = MutableStateFlow(FocusPermissionHelper.getStatus(app))
    val focusProtectionStatus: StateFlow<FocusProtectionStatus> = _focusProtectionStatus.asStateFlow()

    private val _screenTimeTodayMillis = MutableStateFlow(0L)
    val screenTimeTodayMillis: StateFlow<Long> = _screenTimeTodayMillis.asStateFlow()

    val logs: StateFlow<List<ExecutionLogEntity>> = repository.logsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val changeHistory: StateFlow<List<ChangeHistoryEntity>> = repository.changeHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val lostProfile: StateFlow<LostModeProfile> = vaultPrefs.lostModeProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LostModeProfile())

    val hasWallpaperBackup: StateFlow<Boolean> = vaultPrefs.hasWallpaperBackupFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _recordings = MutableStateFlow<List<VaultRecording>>(emptyList())
    val recordings: StateFlow<List<VaultRecording>> = _recordings.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppRef>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppRef>> = _installedApps.asStateFlow()

    private val _hardwareSensors = MutableStateFlow<List<HardwareSensorInfo>>(emptyList())
    val hardwareSensors: StateFlow<List<HardwareSensorInfo>> = _hardwareSensors.asStateFlow()

    private val _connectedDevices = MutableStateFlow(ConnectedDevicesState())
    val connectedDevices: StateFlow<ConnectedDevicesState> = _connectedDevices.asStateFlow()

    private val _pendingAvatarBitmap = MutableStateFlow<Bitmap?>(null)
    val pendingAvatarBitmap: StateFlow<Bitmap?> = _pendingAvatarBitmap.asStateFlow()

    private val _isDeviceAdminActive = MutableStateFlow(DeviceControlHelper.isDeviceAdminActive(app))
    val isDeviceAdminActive: StateFlow<Boolean> = _isDeviceAdminActive.asStateFlow()

    private val _updateState = MutableStateFlow<ReleaseUpdateInfo?>(null)
    val updateState: StateFlow<ReleaseUpdateInfo?> = _updateState.asStateFlow()

    private val _allReleases = MutableStateFlow<List<ReleaseUpdateInfo>>(emptyList())
    val allReleases: StateFlow<List<ReleaseUpdateInfo>> = _allReleases.asStateFlow()

    private val _loadingReleases = MutableStateFlow(false)
    val loadingReleases: StateFlow<Boolean> = _loadingReleases.asStateFlow()

    private val _checkingUpdate = MutableStateFlow(false)
    val checkingUpdate: StateFlow<Boolean> = _checkingUpdate.asStateFlow()

    private val _downloadState = MutableStateFlow<UpdateDownloadState?>(null)
    val downloadState: StateFlow<UpdateDownloadState?> = _downloadState.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Float?>(null)
    val downloadProgress: StateFlow<Float?> = _downloadProgress.asStateFlow()

    private var downloadJob: Job? = null

    private val _discoveryCatalog = MutableStateFlow<DiscoveryCatalog?>(null)
    val discoveryCatalog: StateFlow<DiscoveryCatalog?> = _discoveryCatalog.asStateFlow()

    private val _loadingDiscovery = MutableStateFlow(false)
    val loadingDiscovery: StateFlow<Boolean> = _loadingDiscovery.asStateFlow()

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _isDeviceAdminActive.value = DeviceControlHelper.isDeviceAdminActive(app)
        _focusProtectionStatus.value = FocusPermissionHelper.getStatus(app)
        _recordings.value = MediaVaultRecorder.listRecordings(app)
        viewModelScope.launch(Dispatchers.IO) {
            _installedApps.value = DeviceControlHelper.getInstalledApps(app)
            _hardwareSensors.value = SensorMonitorService.listHardwareSensors(app)
            _connectedDevices.value = DeviceDiscoveryHelper.inspect(app)
            _screenTimeTodayMillis.value = app.focusUsageHelper.getTotalScreenTimeTodayMillis()
            vaultPrefs.setHasWallpaperBackup(WallpaperHelper.hasBackup(app))
            SensorMonitorService.syncWithRoutines(app, repository.getAllRoutinesOnce())
            if (focusRepo.hasAnyRunningRule()) {
                FocusMonitorService.start(app)
            }
        }
    }

    fun saveFocusRule(rule: BlockRule, onDone: () -> Unit) {
        viewModelScope.launch {
            val res = if (rule.id == 0L) focusRepo.createRule(rule) else focusRepo.updateRule(rule)
            handleFocusMutation(res, onSuccess = {
                _toast.value = if (rule.id == 0L) "Focus-in schedule saved" else "Schedule updated"
                if (focusRepo.hasAnyRunningRule()) FocusMonitorService.start(app)
                onDone()
            })
        }
    }

    fun toggleFocusRule(ruleId: Long, enabled: Boolean) {
        viewModelScope.launch {
            val res = focusRepo.toggleRule(ruleId, enabled)
            handleFocusMutation(res, onSuccess = {
                if (enabled && focusRepo.hasAnyRunningRule()) FocusMonitorService.start(app)
            })
        }
    }

    fun deleteFocusRule(rule: BlockRule) {
        viewModelScope.launch {
            val res = focusRepo.deleteRule(rule.id)
            handleFocusMutation(res, onSuccess = {
                _toast.value = "Deleted \"${rule.name}\""
            })
        }
    }

    fun useFiveMinBypass(rule: BlockRule) {
        viewModelScope.launch {
            val res = focusRepo.activateFiveMinBypass(rule.id)
            handleFocusMutation(res, onSuccess = {
                _toast.value = "5-min pass started for \"${rule.name}\" (once)"
                FocusMonitorService.start(app)
            })
        }
    }

    private suspend fun handleFocusMutation(result: RuleMutationResult, onSuccess: suspend () -> Unit) {
        when (result) {
            is RuleMutationResult.Success -> onSuccess()
            is RuleMutationResult.Locked -> {
                val left = ScheduleTimeEvaluator.formatShortDuration(result.remainingMillis)
                _toast.value = "Locked! \"${result.ruleName}\" cannot be changed ($left left)"
            }
            is RuleMutationResult.Invalid -> _toast.value = result.message
        }
    }

    fun refreshConnectedDevices() {
        viewModelScope.launch(Dispatchers.IO) {
            _connectedDevices.value = DeviceDiscoveryHelper.inspect(app)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { vaultPrefs.saveThemeMode(mode) }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch { vaultPrefs.saveFontScale(scale) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { vaultPrefs.saveHapticsEnabled(enabled) }
    }

    fun setClickSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { vaultPrefs.saveClickSoundEnabled(enabled) }
    }

    fun setPerformanceMode(mode: PerformanceMode) {
        viewModelScope.launch { vaultPrefs.savePerformanceMode(mode) }
    }

    fun setScreenTransition(style: ScreenTransitionStyle) {
        viewModelScope.launch { vaultPrefs.saveScreenTransition(style) }
    }

    fun setScreenSpeed(speed: ScreenSpeedMode) {
        viewModelScope.launch { vaultPrefs.saveScreenSpeed(speed) }
    }

    fun setLightPreset(preset: LightPreset) {
        viewModelScope.launch { vaultPrefs.saveLightPreset(preset) }
    }

    fun setLightStyle(style: LightRenderStyle) {
        viewModelScope.launch { vaultPrefs.saveLightStyle(style) }
    }

    fun setCardCornerStyle(style: CardCornerStyle) {
        viewModelScope.launch { vaultPrefs.saveCardCornerStyle(style) }
    }

    fun setGlowIntensity(intensity: Float) {
        viewModelScope.launch { vaultPrefs.saveGlowIntensity(intensity) }
    }

    fun applyWholeLook(
        theme: ThemeMode,
        preset: LightPreset,
        lightStyle: LightRenderStyle,
        corners: CardCornerStyle,
        glow: Float,
        label: String
    ) {
        viewModelScope.launch {
            vaultPrefs.saveThemeMode(theme)
            vaultPrefs.saveLightPreset(preset)
            vaultPrefs.saveLightStyle(lightStyle)
            vaultPrefs.saveCardCornerStyle(corners)
            vaultPrefs.saveGlowIntensity(glow)
            _toast.value = "Applied look: $label"
        }
    }

    fun setAutoCheckUpdatesEnabled(enabled: Boolean) {
        viewModelScope.launch {
            vaultPrefs.saveAutoCheckUpdatesEnabled(enabled)
            AutoUpdateJobService.syncSchedule(app, enabled)
            _toast.value = if (enabled) "Auto-check every 3 days enabled" else "Auto-check disabled"
        }
    }

    fun setOnboardingCompleted(completed: Boolean) {
        viewModelScope.launch { vaultPrefs.saveOnboardingCompleted(completed) }
    }

    fun saveUserProfile(profile: UserProfile) {
        viewModelScope.launch {
            vaultPrefs.saveUserProfile(profile)
            _toast.value = "Profile saved securely"
        }
    }

    fun openAvatarEditor(sourceUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val upright = ImageCropHelper.loadUprightBitmap(app, sourceUri)
            if (upright != null) {
                _pendingAvatarBitmap.value = upright
            } else {
                _toast.value = "Could not load photo"
            }
        }
    }

    fun applyEditedAvatar(bitmap: Bitmap) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = runCatching {
                val path = ImageCropHelper.saveAvatar(app, bitmap)
                val current = userProfile.value
                vaultPrefs.saveUserProfile(current.copy(photoPath = path))
                true
            }.getOrDefault(false)
            _pendingAvatarBitmap.value = null
            _toast.value = if (ok) "Profile photo updated" else "Could not save edited photo"
        }
    }

    fun dismissAvatarEditor() {
        _pendingAvatarBitmap.value = null
    }

    fun saveRoutine(routine: Routine, onSaved: () -> Unit) {
        viewModelScope.launch {
            repository.saveRoutine(routine)
            SensorMonitorService.syncWithRoutines(app, repository.getAllRoutinesOnce())
            _toast.value = if (routine.isMode) "Mode saved" else "Routine saved"
            onSaved()
        }
    }

    fun toggleRoutine(id: Long, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleRoutine(id, enabled)
            SensorMonitorService.syncWithRoutines(app, repository.getAllRoutinesOnce())
        }
    }

    fun deleteRoutine(routine: Routine) {
        viewModelScope.launch {
            repository.deleteRoutine(routine)
            SensorMonitorService.syncWithRoutines(app, repository.getAllRoutinesOnce())
            _toast.value = "Deleted \"${routine.name}\" (Undo in History)"
        }
    }

    fun undoChange(entry: ChangeHistoryEntity) {
        viewModelScope.launch {
            val msg = repository.undoChange(entry)
            SensorMonitorService.syncWithRoutines(app, repository.getAllRoutinesOnce())
            _toast.value = msg
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val json = RoutineBackupCodec.exportBackup(
                routines = repository.getAllRoutinesOnce(),
                themeModeName = themeMode.value.name
            )
            val ok = runCatching {
                app.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                true
            }.getOrDefault(false)
            _toast.value = if (ok) "Backup exported successfully" else "Export failed"
        }
    }

    fun importBackupFromUri(uri: Uri, replaceExisting: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val raw = runCatching {
                app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (raw.isNullOrBlank()) {
                _toast.value = "Could not read backup file"
                return@launch
            }
            val parsed = RoutineBackupCodec.importBackup(raw)
            if (parsed == null) {
                _toast.value = "Invalid PulseRoutines backup file"
                return@launch
            }
            val count = repository.importRoutines(parsed.routines, replaceExisting)
            parsed.themeModeName?.let { name ->
                runCatching { ThemeMode.valueOf(name) }.getOrNull()?.let { vaultPrefs.saveThemeMode(it) }
            }
            SensorMonitorService.syncWithRoutines(app, repository.getAllRoutinesOnce())
            _toast.value = "Restored $count routine${if (count == 1) "" else "s"}"
        }
    }

    fun checkForUpdates() {
        if (_checkingUpdate.value) return
        viewModelScope.launch {
            _checkingUpdate.value = true
            val result = GitHubUpdater.checkForUpdate(BuildConfig.VERSION_NAME)
            _checkingUpdate.value = false
            result.onSuccess { info ->
                vaultPrefs.markUpdateCheckedNow()
                if (info.isUpdateAvailable) {
                    val autoEnabled = appSettings.value.autoCheckUpdatesEnabled
                    if (autoEnabled && _downloadState.value == null) {
                        _updateState.value = null
                        installUpdate(info)
                    } else {
                        _updateState.value = info
                    }
                } else {
                    _updateState.value = info
                    _toast.value = "You're on the latest version (v${BuildConfig.VERSION_NAME})"
                }
            }.onFailure { err ->
                _toast.value = "Update check failed: ${err.message ?: "offline"}"
            }
        }
    }

    fun refreshAllReleases() {
        if (_loadingReleases.value) return
        viewModelScope.launch {
            _loadingReleases.value = true
            val result = GitHubUpdater.fetchAllReleases(BuildConfig.VERSION_NAME)
            _loadingReleases.value = false
            result.onSuccess { list ->
                _allReleases.value = list
            }.onFailure { err ->
                _toast.value = "Could not load releases: ${err.message ?: "offline"}"
            }
        }
    }

    fun installUpdate(info: ReleaseUpdateInfo) {
        if (_downloadState.value != null) return
        downloadJob = viewModelScope.launch {
            _downloadState.value = UpdateDownloadState(info.latestTag, 0f, 0L, info.apkSizeBytes.coerceAtLeast(1L))
            _downloadProgress.value = 0f
            val result = GitHubUpdater.downloadAndLaunchInstaller(app, info) { state ->
                _downloadState.value = state
                _downloadProgress.value = state.progress
            }
            _downloadState.value = null
            _downloadProgress.value = null
            downloadJob = null
            result.onSuccess {
                _updateState.value = null
                _toast.value = "Opening installer for ${info.latestTag}…"
            }.onFailure { err ->
                if (err is kotlinx.coroutines.CancellationException) {
                    _toast.value = "Download cancelled"
                } else {
                    _toast.value = "Download failed: ${err.message ?: "error"}"
                }
            }
        }
    }

    fun cancelUpdateDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _downloadState.value = null
        _downloadProgress.value = null
    }

    fun refreshDiscovery() {
        if (_loadingDiscovery.value) return
        viewModelScope.launch {
            _loadingDiscovery.value = true
            val catalog = DiscoveryCatalogRepository.fetchLiveOrFallback(app)
            _discoveryCatalog.value = catalog
            _loadingDiscovery.value = false
            _toast.value = if (catalog.isFromLiveGitHub) {
                "Synced live catalog v${catalog.catalogVersion}"
            } else {
                "Loaded offline bundled templates"
            }
        }
    }

    fun enableDiscoveryRoutine(template: DiscoveryRoutineTemplate) {
        viewModelScope.launch {
            repository.saveRoutine(template.routine.copy(id = 0L, isEnabled = true))
            SensorMonitorService.syncWithRoutines(app, repository.getAllRoutinesOnce())
            _toast.value = "Enabled \"${template.name}\""
        }
    }

    fun enableDiscoveryFocusSchedule(template: DiscoveryFocusTemplate) {
        viewModelScope.launch {
            val res = focusRepo.createRule(template.rule.copy(id = 0L, isEnabled = true))
            handleFocusMutation(res, onSuccess = {
                if (focusRepo.hasAnyRunningRule()) FocusMonitorService.start(app)
                _toast.value = "Enabled \"${template.name}\""
            })
        }
    }

    fun dismissUpdateDialog() {
        _updateState.value = null
    }

    fun runRoutineNow(routine: Routine) {
        RoutineExecutorService.startRoutine(app, routine.id, "Manual run")
        _toast.value = "Running \"${routine.name}\""
    }

    fun stopAllAudioAndSiren() {
        RoutineExecutorService.stopActive(app)
        SirenGenerator.stop()
        StandaloneAudioPlayer.stop()
        _toast.value = "Stopped audio & siren"
    }

    fun saveLostProfile(profile: LostModeProfile) {
        viewModelScope.launch {
            vaultPrefs.saveLostModeProfile(profile)
            _toast.value = "Lost Mode saved (AES-256)"
        }
    }

    fun applyTestWallpaper(profile: LostModeProfile) {
        viewModelScope.launch {
            vaultPrefs.saveLostModeProfile(profile)
            val ok = WallpaperHelper.applyLostModeWallpaper(app, profile)
            vaultPrefs.setHasWallpaperBackup(WallpaperHelper.hasBackup(app))
            _toast.value = if (ok) "Temp wallpaper applied" else "Wallpaper failed"
        }
    }

    fun restoreWallpaper() {
        viewModelScope.launch {
            val ok = WallpaperHelper.restoreOriginalWallpaper(app)
            vaultPrefs.setHasWallpaperBackup(WallpaperHelper.hasBackup(app))
            _toast.value = if (ok) "Original wallpaper restored" else "No backup found"
        }
    }

    fun testShortSiren() {
        viewModelScope.launch {
            _toast.value = "Playing 5s test siren"
            SirenGenerator.playSiren(app, durationSeconds = 5)
        }
    }

    fun playVaultClip(recording: VaultRecording) {
        if (recording.isPhoto || recording.isVideo) {
            runCatching {
                val file = java.io.File(recording.absolutePath)
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    app,
                    "${app.packageName}.fileprovider",
                    file
                )
                val mime = if (recording.isVideo) "video/mp4" else "image/jpeg"
                val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, mime)
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                app.startActivity(intent)
            }.onFailure {
                _toast.value = "No viewer app found for ${recording.fileName}"
            }
            return
        }
        viewModelScope.launch {
            StandaloneAudioPlayer.playAndWait(app, "file://${recording.absolutePath}", true)
        }
    }

    fun deleteVaultClip(recording: VaultRecording) {
        MediaVaultRecorder.deleteRecording(recording.absolutePath)
        refresh()
        _toast.value = "Deleted ${recording.fileName}"
    }

    fun clearLogs() {
        viewModelScope.launch {
            repository.clearLogs()
            _toast.value = "Execution logs cleared"
        }
    }

    fun clearChangeHistory() {
        viewModelScope.launch {
            repository.clearChangeHistory()
            _toast.value = "Change history cleared"
        }
    }

    fun clearToast() {
        _toast.value = null
    }
}
