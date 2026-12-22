package com.pulseroutines.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pulseroutines.app.domain.model.LostModeProfile
import com.pulseroutines.app.security.KeystoreCipher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.vaultDataStore: DataStore<Preferences> by preferencesDataStore(name = "pulse_vault_prefs")

/**
 * Stores sensitive Lost-Mode owner contact fields encrypted via hardware-backed
 * AndroidKeyStore AES-256-GCM ([KeystoreCipher]).
 */
class VaultPreferences(private val context: Context) {

    private object Keys {
        val OWNER_NAME_ENC = stringPreferencesKey("owner_name_enc")
        val CONTACT_PHONE_ENC = stringPreferencesKey("contact_phone_enc")
        val RETURN_MESSAGE_ENC = stringPreferencesKey("return_message_enc")
        val REWARD_NOTE_ENC = stringPreferencesKey("reward_note_enc")
        val LOST_MODE_ACTIVE = booleanPreferencesKey("lost_mode_active")
        val HAS_WALLPAPER_BACKUP = booleanPreferencesKey("has_wallpaper_backup")
        val SEEDED_DEFAULTS = booleanPreferencesKey("seeded_defaults")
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

    suspend fun hasSeededDefaults(): Boolean =
        context.vaultDataStore.data.first()[Keys.SEEDED_DEFAULTS] ?: false

    suspend fun markSeededDefaults() {
        context.vaultDataStore.edit { prefs -> prefs[Keys.SEEDED_DEFAULTS] = true }
    }
}
