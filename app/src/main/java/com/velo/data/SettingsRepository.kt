package com.velo.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.velo.engine.detection.ShakeProfile
import com.velo.engine.detection.TiltAction
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** ترحيل صامت من SharedPreferences القديمة "velo_prefs" (نفس أسماء المفاتيح). */
private val Context.veloDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "velo_settings",
    produceMigrations = { context ->
        listOf(SharedPreferencesMigration(context, "velo_prefs"))
    },
)

private object Keys {
    val sensitivity = floatPreferencesKey("sensitivity_g")
    val jerk = floatPreferencesKey("jerk_threshold_gps")
    val cooldown = floatPreferencesKey("cooldown_ms")
    val distance = floatPreferencesKey("swipe_distance_pct")
    val duration = floatPreferencesKey("swipe_duration_ms")
    val profile = stringPreferencesKey("shake_profile")
    val direction = booleanPreferencesKey("direction_enabled")
    val invert = booleanPreferencesKey("invert_direction")
    val doubleShake = booleanPreferencesKey("double_shake_enabled")
    val doubleWindow = floatPreferencesKey("double_shake_window_ms")
    val jerkFilter = booleanPreferencesKey("jerk_filter_enabled")
    val pocket = booleanPreferencesKey("pocket_mode_enabled")
    val tilt = booleanPreferencesKey("tilt_enabled")
    val tiltLeft = stringPreferencesKey("tilt_left_action")
    val tiltRight = stringPreferencesKey("tilt_right_action")
}

class SettingsRepository(private val context: Context) {

    val settings: Flow<VeloSettings> = context.veloDataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { it.toVeloSettings() }

    suspend fun load(): VeloSettings = settings.first()

    suspend fun save(s: VeloSettings) {
        context.veloDataStore.edit { p ->
            p[Keys.sensitivity] = s.sensitivityG
            p[Keys.jerk] = s.jerkThresholdGps
            p[Keys.cooldown] = s.cooldownMs
            p[Keys.distance] = s.swipeDistancePct
            p[Keys.duration] = s.swipeDurationMs
            p[Keys.profile] = s.profile.name
            p[Keys.direction] = s.directionEnabled
            p[Keys.invert] = s.invertDirection
            p[Keys.doubleShake] = s.doubleShakeEnabled
            p[Keys.doubleWindow] = s.doubleShakeWindowMs
            p[Keys.jerkFilter] = s.jerkFilterEnabled
            p[Keys.pocket] = s.pocketModeEnabled
            p[Keys.tilt] = s.tiltEnabled
            p[Keys.tiltLeft] = s.tiltLeftAction.name
            p[Keys.tiltRight] = s.tiltRightAction.name
        }
    }
}

private fun Preferences.toVeloSettings(): VeloSettings {
    val d = VeloSettings()
    return VeloSettings(
        sensitivityG = this[Keys.sensitivity] ?: d.sensitivityG,
        jerkThresholdGps = this[Keys.jerk] ?: d.jerkThresholdGps,
        cooldownMs = this[Keys.cooldown] ?: d.cooldownMs,
        swipeDistancePct = this[Keys.distance] ?: d.swipeDistancePct,
        swipeDurationMs = this[Keys.duration] ?: d.swipeDurationMs,
        profile = this[Keys.profile]?.let { name -> ShakeProfile.entries.firstOrNull { it.name == name } } ?: d.profile,
        directionEnabled = this[Keys.direction] ?: d.directionEnabled,
        invertDirection = this[Keys.invert] ?: d.invertDirection,
        doubleShakeEnabled = this[Keys.doubleShake] ?: d.doubleShakeEnabled,
        doubleShakeWindowMs = this[Keys.doubleWindow] ?: d.doubleShakeWindowMs,
        jerkFilterEnabled = this[Keys.jerkFilter] ?: d.jerkFilterEnabled,
        pocketModeEnabled = this[Keys.pocket] ?: d.pocketModeEnabled,
        tiltEnabled = this[Keys.tilt] ?: d.tiltEnabled,
        tiltLeftAction = this[Keys.tiltLeft]?.let { name -> TiltAction.entries.firstOrNull { it.name == name } } ?: d.tiltLeftAction,
        tiltRightAction = this[Keys.tiltRight]?.let { name -> TiltAction.entries.firstOrNull { it.name == name } } ?: d.tiltRightAction,
    )
}
