package com.velo.engine

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "velo_settings")

/** Persists [ShakeSettings] in Jetpack DataStore (Preferences). */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val SHAKE_THRESHOLD = floatPreferencesKey("shake_threshold")
        val COOLDOWN_MS = longPreferencesKey("cooldown_ms")
        val SCROLL_DISTANCE_RATIO = floatPreferencesKey("scroll_distance_ratio")
        val SCROLL_DURATION_MS = longPreferencesKey("scroll_duration_ms")
        val SCROLL_COUNT_DATE = longPreferencesKey("scroll_count_date")
        val SCROLL_COUNT = longPreferencesKey("scroll_count")
        val PERMISSION_SKIPPED = booleanPreferencesKey("permission_skipped")
        val CAPSULE_POS_X = floatPreferencesKey("capsule_pos_x")
        val CAPSULE_POS_Y = floatPreferencesKey("capsule_pos_y")
    }

    val settingsFlow: Flow<ShakeSettings> = context.dataStore.data.map { prefs ->
        val rawCooldown = prefs[Keys.COOLDOWN_MS] ?: 1000L
        val safeCooldown = rawCooldown.coerceAtLeast(800L)

        ShakeSettings(
            shakeThreshold = prefs[Keys.SHAKE_THRESHOLD] ?: 2.0f,
            cooldownMs = safeCooldown,
            scrollDistanceRatio = prefs[Keys.SCROLL_DISTANCE_RATIO] ?: 0.72f,
            scrollDurationMs = prefs[Keys.SCROLL_DURATION_MS] ?: 300L
        )
    }

    suspend fun loadScrollCountFor(dateEpochDay: Long): Int {
        val prefs = context.dataStore.data.first()
        val storedDate = prefs[Keys.SCROLL_COUNT_DATE] ?: -1L
        return if (storedDate == dateEpochDay) {
            prefs[Keys.SCROLL_COUNT] ?: 0
        } else 0
    }

    suspend fun saveScrollCount(dateEpochDay: Long, count: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SCROLL_COUNT_DATE] = dateEpochDay
            prefs[Keys.SCROLL_COUNT] = count.toLong()
        }
    }

    suspend fun loadPermissionSkipped(): Boolean {
        return context.dataStore.data.first()[Keys.PERMISSION_SKIPPED] ?: false
    }

    suspend fun savePermissionSkipped(skipped: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PERMISSION_SKIPPED] = skipped
        }
    }

    suspend fun loadCapsulePosition(): Pair<Float, Float> {
        val prefs = context.dataStore.data.first()
        return prefs[Keys.CAPSULE_POS_X] ?: 0f to prefs[Keys.CAPSULE_POS_Y] ?: 0f
    }

    suspend fun saveCapsulePosition(x: Float, y: Float) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CAPSULE_POS_X] = x
            prefs[Keys.CAPSULE_POS_Y] = y
        }
    }

    suspend fun updateSettings(settings: ShakeSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SHAKE_THRESHOLD] = settings.shakeThreshold
            prefs[Keys.COOLDOWN_MS] = settings.cooldownMs.coerceAtLeast(800L)
            prefs[Keys.SCROLL_DISTANCE_RATIO] = settings.scrollDistanceRatio
            prefs[Keys.SCROLL_DURATION_MS] = settings.scrollDurationMs
        }
    }
}
