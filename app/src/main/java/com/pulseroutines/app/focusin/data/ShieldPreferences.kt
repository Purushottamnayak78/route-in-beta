package com.pulseroutines.app.focusin.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pulseroutines.app.focusin.domain.TimeAnchor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.focusShieldStore: DataStore<Preferences> by preferencesDataStore(name = "focus_in_shield_prefs")

class ShieldPreferences(private val context: Context) {

    private object Keys {
        val ANCHOR_WALL = longPreferencesKey("anchor_wall")
        val ANCHOR_ELAPSED = longPreferencesKey("anchor_elapsed")
        val ANCHOR_BOOT = intPreferencesKey("anchor_boot")
        val LOCKED_UNTIL = longPreferencesKey("locked_until")
    }

    val anchorFlow: Flow<TimeAnchor?> = context.focusShieldStore.data.map { prefs ->
        val lockedUntil = prefs[Keys.LOCKED_UNTIL] ?: 0L
        if (lockedUntil <= 0L) null
        else TimeAnchor(
            anchorWallMillis = prefs[Keys.ANCHOR_WALL] ?: 0L,
            anchorElapsedMillis = prefs[Keys.ANCHOR_ELAPSED] ?: 0L,
            anchorBootCount = prefs[Keys.ANCHOR_BOOT] ?: -1,
            lockedUntilWallMillis = lockedUntil
        )
    }

    suspend fun getAnchor(): TimeAnchor? = anchorFlow.first()

    suspend fun saveAnchor(anchor: TimeAnchor) {
        context.focusShieldStore.edit { prefs ->
            prefs[Keys.ANCHOR_WALL] = anchor.anchorWallMillis
            prefs[Keys.ANCHOR_ELAPSED] = anchor.anchorElapsedMillis
            prefs[Keys.ANCHOR_BOOT] = anchor.anchorBootCount
            prefs[Keys.LOCKED_UNTIL] = anchor.lockedUntilWallMillis
        }
    }

    suspend fun clearAnchor() {
        context.focusShieldStore.edit { prefs ->
            prefs.remove(Keys.ANCHOR_WALL)
            prefs.remove(Keys.ANCHOR_ELAPSED)
            prefs.remove(Keys.ANCHOR_BOOT)
            prefs.remove(Keys.LOCKED_UNTIL)
        }
    }
}
