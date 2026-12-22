package com.pulseroutines.app.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pulseroutines.app.PulseRoutinesApp
import com.pulseroutines.app.data.local.ExecutionLogEntity
import com.pulseroutines.app.domain.model.InstalledAppRef
import com.pulseroutines.app.domain.model.LostModeProfile
import com.pulseroutines.app.domain.model.Routine
import com.pulseroutines.app.domain.model.ThemeMode
import com.pulseroutines.app.domain.model.VaultRecording
import com.pulseroutines.app.engine.DeviceControlHelper
import com.pulseroutines.app.engine.MediaVaultRecorder
import com.pulseroutines.app.engine.RoutineExecutorService
import com.pulseroutines.app.engine.SirenGenerator
import com.pulseroutines.app.engine.StandaloneAudioPlayer
import com.pulseroutines.app.engine.WallpaperHelper
import kotlinx.coroutines.Dispatchers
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

    val themeMode: StateFlow<ThemeMode> = vaultPrefs.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)

    val routines: StateFlow<List<Routine>> = repository.routinesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val logs: StateFlow<List<ExecutionLogEntity>> = repository.logsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val lostProfile: StateFlow<LostModeProfile> = vaultPrefs.lostModeProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LostModeProfile())

    val hasWallpaperBackup: StateFlow<Boolean> = vaultPrefs.hasWallpaperBackupFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _recordings = MutableStateFlow<List<VaultRecording>>(emptyList())
    val recordings: StateFlow<List<VaultRecording>> = _recordings.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppRef>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppRef>> = _installedApps.asStateFlow()

    private val _isDeviceAdminActive = MutableStateFlow(DeviceControlHelper.isDeviceAdminActive(app))
    val isDeviceAdminActive: StateFlow<Boolean> = _isDeviceAdminActive.asStateFlow()

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _isDeviceAdminActive.value = DeviceControlHelper.isDeviceAdminActive(app)
        _recordings.value = MediaVaultRecorder.listRecordings(app)
        viewModelScope.launch(Dispatchers.IO) {
            _installedApps.value = DeviceControlHelper.getInstalledApps(app)
            vaultPrefs.setHasWallpaperBackup(WallpaperHelper.hasBackup(app))
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { vaultPrefs.saveThemeMode(mode) }
    }

    fun saveRoutine(routine: Routine, onSaved: () -> Unit) {
        viewModelScope.launch {
            repository.saveRoutine(routine)
            _toast.value = if (routine.isMode) "Mode saved" else "Routine saved"
            onSaved()
        }
    }

    fun toggleRoutine(id: Long, enabled: Boolean) {
        viewModelScope.launch { repository.toggleRoutine(id, enabled) }
    }

    fun deleteRoutine(routine: Routine) {
        viewModelScope.launch {
            repository.deleteRoutine(routine)
            _toast.value = "Deleted \"${routine.name}\""
        }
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
            _toast.value = "Saved encrypted with Keystore AES-256"
        }
    }

    fun applyTestWallpaper(profile: LostModeProfile) {
        viewModelScope.launch {
            vaultPrefs.saveLostModeProfile(profile)
            val ok = WallpaperHelper.applyLostModeWallpaper(app, profile)
            vaultPrefs.setHasWallpaperBackup(WallpaperHelper.hasBackup(app))
            _toast.value = if (ok) "Temp wallpaper applied (backup saved)" else "Wallpaper update failed"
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
            _toast.value = "History cleared"
        }
    }

    fun clearToast() {
        _toast.value = null
    }
}
