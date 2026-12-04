package com.velo.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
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
    // المرحلة 2
    val haptics = booleanPreferencesKey("haptic_enabled")
    val hapticStrength = stringPreferencesKey("haptic_strength")
    val sound = booleanPreferencesKey("sound_enabled")
    val volumeKeys = booleanPreferencesKey("volume_keys_enabled")
    val volumeScope = stringPreferencesKey("volume_keys_scope")
    val capsuleSize = stringPreferencesKey("capsule_size")
    val capsuleOpacity = floatPreferencesKey("capsule_opacity")
    val autoHide = booleanPreferencesKey("capsule_autohide_enabled")
    val autoHideMs = floatPreferencesKey("capsule_autohide_ms")
    val capsuleTheme = stringPreferencesKey("capsule_theme")
    val customColor = intPreferencesKey("capsule_custom_color")
    // ترحيل لمرة واحدة: الافتراضيات الجديدة (بدون فلتر ارتجاج وبدون كشف اتجاه)
    val thresholdOnlyDefaults = booleanPreferencesKey("threshold_only_defaults")
    // ترحيل لمرة واحدة: مدة السحب الافتراضية القديمة 180ms تصبح 250ms
    val swipeDuration250 = booleanPreferencesKey("swipe_duration_default_250")
}

class SettingsRepository(private val context: Context) {

    private val raw = context.veloDataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }

    val settings: Flow<VeloSettings> = raw.map { it.toVeloSettings() }

    suspend fun load(): VeloSettings {
        val prefs = raw.first()
        var s = prefs.toVeloSettings()
        if (prefs[Keys.thresholdOnlyDefaults] != true) {
            context.veloDataStore.edit {
                it[Keys.jerkFilter] = false
                it[Keys.direction] = false
                it[Keys.thresholdOnlyDefaults] = true
            }
            s = s.copy(jerkFilterEnabled = false, directionEnabled = false)
        }
        if (prefs[Keys.swipeDuration250] != true) {
            val fixed = if (s.swipeDurationMs == 180f) s.copy(swipeDurationMs = 250f) else s
            context.veloDataStore.edit {
                if (fixed.swipeDurationMs != s.swipeDurationMs) it[Keys.duration] = fixed.swipeDurationMs
                it[Keys.swipeDuration250] = true
            }
            s = fixed
        }
        return s
    }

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
            p[Keys.haptics] = s.hapticEnabled
            p[Keys.hapticStrength] = s.hapticStrength.name
            p[Keys.sound] = s.soundEnabled
            p[Keys.volumeKeys] = s.volumeKeysEnabled
            p[Keys.volumeScope] = s.volumeKeyScope.name
            p[Keys.capsuleSize] = s.capsuleSize.name
            p[Keys.capsuleOpacity] = s.capsuleOpacity
            p[Keys.autoHide] = s.autoHideEnabled
            p[Keys.autoHideMs] = s.autoHideMs
            p[Keys.capsuleTheme] = s.capsuleTheme.name
            p[Keys.customColor] = s.customColorArgb
        }
    }
}

private inline fun <reified T : Enum<T>> parseEnum(name: String?, default: T): T =
    name?.let { n -> enumValues<T>().firstOrNull { it.name == n } } ?: default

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
        hapticEnabled = this[Keys.haptics] ?: d.hapticEnabled,
        hapticStrength = parseEnum(this[Keys.hapticStrength], d.hapticStrength),
        soundEnabled = this[Keys.sound] ?: d.soundEnabled,
        volumeKeysEnabled = this[Keys.volumeKeys] ?: d.volumeKeysEnabled,
        volumeKeyScope = parseEnum(this[Keys.volumeScope], d.volumeKeyScope),
        capsuleSize = parseEnum(this[Keys.capsuleSize], d.capsuleSize),
        capsuleOpacity = this[Keys.capsuleOpacity] ?: d.capsuleOpacity,
        autoHideEnabled = this[Keys.autoHide] ?: d.autoHideEnabled,
        autoHideMs = this[Keys.autoHideMs] ?: d.autoHideMs,
        capsuleTheme = parseEnum(this[Keys.capsuleTheme], d.capsuleTheme),
        customColorArgb = this[Keys.customColor] ?: d.customColorArgb,
    )
}
