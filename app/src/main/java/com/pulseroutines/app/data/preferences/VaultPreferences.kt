package com.pulseroutines.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pulseroutines.app.domain.model.AppSettingsPrefs
import com.pulseroutines.app.domain.model.LostModeProfile
import com.pulseroutines.app.domain.model.PerformanceMode
import com.pulseroutines.app.domain.model.ThemeMode
import com.pulseroutines.app.domain.model.UserProfile
import com.pulseroutines.app.security.KeystoreCipher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.vaultDataStore: DataStore<Preferences> by preferencesDataStore(name = "pulse_vault_prefs")

class VaultPreferences(private val context: Context) {

    private object Keys {
        val OWNER_NAME_ENC = stringPreferencesKey("owner_name_enc")
        val CONTACT_PHONE_ENC = stringPreferencesKey("contact_phone_enc")
        val RETURN_MESSAGE_ENC = stringPreferencesKey("return_message_enc")
        val REWARD_NOTE_ENC = stringPreferencesKey("reward_note_enc")
        val LOST_MODE_ACTIVE = booleanPreferencesKey("lost_mode_active")
        val HAS_WALLPAPER_BACKUP = booleanPreferencesKey("has_wallpaper_backup")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val CLICK_SOUND_ENABLED = booleanPreferencesKey("click_sound_enabled")
        val PERFORMANCE_MODE = stringPreferencesKey("performance_mode")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val LAST_UPDATE_CHECK_MS = longPreferencesKey("last_update_check_ms")
        val PROFILE_NAME_ENC = stringPreferencesKey("profile_name_enc")
        val PROFILE_BIO_ENC = stringPreferencesKey("profile_bio_enc")
        val PROFILE_CONTACT_ENC = stringPreferencesKey("profile_contact_enc")
        val PROFILE_PHOTO_PATH = stringPreferencesKey("profile_photo_path")
    }

    val themeModeFlow: Flow<ThemeMode> = context.vaultDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name
        runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.LIGHT)
    }

    val appSettingsFlow: Flow<AppSettingsPrefs> = context.vaultDataStore.data.map { prefs ->
        val themeRaw = prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name
        val perfRaw = prefs[Keys.PERFORMANCE_MODE] ?: PerformanceMode.PERFORMANCE.name
        AppSettingsPrefs(
            themeMode = runCatching { ThemeMode.valueOf(themeRaw) }.getOrDefault(ThemeMode.LIGHT),
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.35f),
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            clickSoundEnabled = prefs[Keys.CLICK_SOUND_ENABLED] ?: true,
            performanceMode = runCatching { PerformanceMode.valueOf(perfRaw) }.getOrDefault(PerformanceMode.PERFORMANCE),
            autoCheckUpdatesEnabled = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            lastUpdateCheckMillis = prefs[Keys.LAST_UPDATE_CHECK_MS] ?: 0L
        )
    }

    val userProfileFlow: Flow<UserProfile> = context.vaultDataStore.data.map { prefs ->
        UserProfile(
            name = KeystoreCipher.decrypt(prefs[Keys.PROFILE_NAME_ENC].orEmpty()),
            bio = KeystoreCipher.decrypt(prefs[Keys.PROFILE_BIO_ENC].orEmpty()),
            emailOrPhone = KeystoreCipher.decrypt(prefs[Keys.PROFILE_CONTACT_ENC].orEmpty()),
            photoPath = prefs[Keys.PROFILE_PHOTO_PATH].orEmpty()
        )
    }

    val lostModeProfileFlow: Flow<LostModeProfile> = context.vaultDataStore.data.map { prefs ->
        LostModeProfile(
            ownerName = KeystoreCipher.decrypt(prefs[Keys.OWNER_NAME_ENC].orEmpty()),
            contactPhone = KeystoreCipher.decrypt(prefs[Keys.CONTACT_PHONE_ENC].orEmpty()),
            message = KeystoreCipher.decrypt(prefs[Keys.RETURN_MESSAGE_ENC].orEmpty())
                .ifBlank { "Lost phone — please call the number below to return it safely." },
            rewardNote = KeystoreCipher.decrypt(prefs[Keys.REWARD_NOTE_ENC].orEmpty())
        )
    }

    val isLostModeActiveFlow: Flow<Boolean> = context.vaultDataStore.data.map { prefs ->
        prefs[Keys.LOST_MODE_ACTIVE] ?: false
    }

    val hasWallpaperBackupFlow: Flow<Boolean> = context.vaultDataStore.data.map { prefs ->
        prefs[Keys.HAS_WALLPAPER_BACKUP] ?: false
    }

    suspend fun getLostModeProfile(): LostModeProfile = lostModeProfileFlow.first()

    suspend fun saveThemeMode(mode: ThemeMode) {
        context.vaultDataStore.edit { prefs -> prefs[Keys.THEME_MODE] = mode.name }
    }

    suspend fun saveFontScale(scale: Float) {
        context.vaultDataStore.edit { prefs -> prefs[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.35f) }
    }

    suspend fun saveHapticsEnabled(enabled: Boolean) {
        context.vaultDataStore.edit { prefs -> prefs[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun saveClickSoundEnabled(enabled: Boolean) {
        context.vaultDataStore.edit { prefs -> prefs[Keys.CLICK_SOUND_ENABLED] = enabled }
    }

    suspend fun savePerformanceMode(mode: PerformanceMode) {
        context.vaultDataStore.edit { prefs -> prefs[Keys.PERFORMANCE_MODE] = mode.name }
    }

    suspend fun saveAutoCheckUpdatesEnabled(enabled: Boolean) {
        context.vaultDataStore.edit { prefs -> prefs[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun saveOnboardingCompleted(completed: Boolean) {
        context.vaultDataStore.edit { prefs -> prefs[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun markUpdateCheckedNow() {
        context.vaultDataStore.edit { prefs -> prefs[Keys.LAST_UPDATE_CHECK_MS] = System.currentTimeMillis() }
    }

    suspend fun saveUserProfile(profile: UserProfile) {
        context.vaultDataStore.edit { prefs ->
            prefs[Keys.PROFILE_NAME_ENC] = KeystoreCipher.encrypt(profile.name.trim())
            prefs[Keys.PROFILE_BIO_ENC] = KeystoreCipher.encrypt(profile.bio.trim())
            prefs[Keys.PROFILE_CONTACT_ENC] = KeystoreCipher.encrypt(profile.emailOrPhone.trim())
            prefs[Keys.PROFILE_PHOTO_PATH] = profile.photoPath
        }
    }

    suspend fun saveLostModeProfile(profile: LostModeProfile) {
        context.vaultDataStore.edit { prefs ->
            prefs[Keys.OWNER_NAME_ENC] = KeystoreCipher.encrypt(profile.ownerName.trim())
            prefs[Keys.CONTACT_PHONE_ENC] = KeystoreCipher.encrypt(profile.contactPhone.trim())
            prefs[Keys.RETURN_MESSAGE_ENC] = KeystoreCipher.encrypt(profile.message.trim())
            prefs[Keys.REWARD_NOTE_ENC] = KeystoreCipher.encrypt(profile.rewardNote.trim())
        }
    }

    suspend fun setLostModeActive(active: Boolean) {
        context.vaultDataStore.edit { prefs -> prefs[Keys.LOST_MODE_ACTIVE] = active }
    }

    suspend fun setHasWallpaperBackup(exists: Boolean) {
        context.vaultDataStore.edit { prefs -> prefs[Keys.HAS_WALLPAPER_BACKUP] = exists }
    }
}
