package com.pulseroutines.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pulseroutines.app.domain.model.LostModeProfile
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
        val PROFILE_NAME_ENC = stringPreferencesKey("profile_name_enc")
        val PROFILE_BIO_ENC = stringPreferencesKey("profile_bio_enc")
        val PROFILE_CONTACT_ENC = stringPreferencesKey("profile_contact_enc")
        val PROFILE_PHOTO_PATH = stringPreferencesKey("profile_photo_path")
    }

    val themeModeFlow: Flow<ThemeMode> = context.vaultDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name
        runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.LIGHT)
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
