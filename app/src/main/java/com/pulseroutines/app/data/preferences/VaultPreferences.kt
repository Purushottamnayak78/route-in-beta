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
import com.pulseroutines.app.domain.model.CardCornerStyle
import com.pulseroutines.app.domain.model.LightPreset
import com.pulseroutines.app.domain.model.LightRenderStyle
import com.pulseroutines.app.domain.model.LostModeProfile
import com.pulseroutines.app.domain.model.PerformanceMode
import com.pulseroutines.app.domain.model.ScreenSpeedMode
import com.pulseroutines.app.domain.model.ScreenTransitionStyle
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
        val SCREEN_TRANSITION = stringPreferencesKey("screen_transition")
        val SCREEN_SPEED = stringPreferencesKey("screen_speed")
        val LIGHT_PRESET = stringPreferencesKey("light_preset")
        val LIGHT_STYLE = stringPreferencesKey("light_style")
        val CARD_CORNER_STYLE = stringPreferencesKey("card_corner_style")
        val GLOW_INTENSITY = floatPreferencesKey("glow_intensity")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val LAST_UPDATE_CHECK_MS = longPreferencesKey("last_update_check_ms")
        val PROFILE_NAME_ENC = stringPreferencesKey("profile_name_enc")
        val PROFILE_BIO_ENC = stringPreferencesKey("profile_bio_enc")
        val PROFILE_CONTACT_ENC = stringPreferencesKey("profile_contact_enc")
        val PROFILE_PHOTO_PATH = stringPreferencesKey("profile_photo_path")
    }

    val themeModeFlow: Flow<ThemeMode> = context.vaultDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: ThemeMode.BLACK.name
        runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.BLACK)
    }

    val appSettingsFlow: Flow<AppSettingsPrefs> = context.vaultDataStore.data.map { prefs ->
        val themeRaw = prefs[Keys.THEME_MODE] ?: ThemeMode.BLACK.name
        val perfRaw = prefs[Keys.PERFORMANCE_MODE] ?: PerformanceMode.PERFORMANCE.name
        val transRaw = prefs[Keys.SCREEN_TRANSITION] ?: ScreenTransitionStyle.FADE.name
        val speedRaw = prefs[Keys.SCREEN_SPEED] ?: ScreenSpeedMode.FASTEST.name
        val presetRaw = prefs[Keys.LIGHT_PRESET] ?: LightPreset.OCEAN.name
        val styleRaw = prefs[Keys.LIGHT_STYLE] ?: LightRenderStyle.SMOOTH.name
        val cornerRaw = prefs[Keys.CARD_CORNER_STYLE] ?: CardCornerStyle.BALANCED.name
        AppSettingsPrefs(
            themeMode = runCatching { ThemeMode.valueOf(themeRaw) }.getOrDefault(ThemeMode.BLACK),
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.35f),
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            clickSoundEnabled = prefs[Keys.CLICK_SOUND_ENABLED] ?: true,
            performanceMode = runCatching { PerformanceMode.valueOf(perfRaw) }.getOrDefault(PerformanceMode.PERFORMANCE),
            screenTransition = runCatching { ScreenTransitionStyle.valueOf(transRaw) }.getOrDefault(ScreenTransitionStyle.FADE),
            screenSpeed = runCatching { ScreenSpeedMode.valueOf(speedRaw) }.getOrDefault(ScreenSpeedMode.FASTEST),
            lightPreset = runCatching { LightPreset.valueOf(presetRaw) }.getOrDefault(LightPreset.OCEAN),
            lightStyle = runCatching { LightRenderStyle.valueOf(styleRaw) }.getOrDefault(LightRenderStyle.SMOOTH),
            cardCornerStyle = runCatching { CardCornerStyle.valueOf(cornerRaw) }.getOrDefault(CardCornerStyle.BALANCED),
            glowIntensity = (prefs[Keys.GLOW_INTENSITY] ?: 0.72f).coerceIn(0f, 1f),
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

    suspend fun saveScreenTransition(style: ScreenTransitionStyle) {
        context.vaultDataStore.edit { prefs -> prefs[Keys.SCREEN_TRANSITION] = style.name }
    }

    suspend fun saveScreenSpeed(speed: ScreenSpeedMode) {
        context.vaultDataStore.edit { prefs -> prefs[Keys.SCREEN_SPEED] = speed.name }
    }

    suspend fun saveLightPreset(preset: LightPreset) {
        context.vaultDataStore.edit { prefs -> prefs[Keys.LIGHT_PRESET] = preset.name }
    }

    suspend fun saveLightStyle(style: LightRenderStyle) {
        context.vaultDataStore.edit { prefs -> prefs[Keys.LIGHT_STYLE] = style.name }
    }

    suspend fun saveCardCornerStyle(style: CardCornerStyle) {
        context.vaultDataStore.edit { prefs -> prefs[Keys.CARD_CORNER_STYLE] = style.name }
    }

    suspend fun saveGlowIntensity(intensity: Float) {
        context.vaultDataStore.edit { prefs -> prefs[Keys.GLOW_INTENSITY] = intensity.coerceIn(0f, 1f) }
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
