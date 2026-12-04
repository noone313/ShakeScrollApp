package com.velo.engine.detection

import com.velo.R
import com.velo.data.VeloSettings
import androidx.annotation.StringRes

enum class ShakeProfile(@StringRes val labelRes: Int) {
    STATIONARY(R.string.profile_stationary),
    WALKING(R.string.profile_walking),
    TRANSIT(R.string.profile_transit),
    LYING(R.string.profile_lying),
}

enum class TiltAction(@StringRes val labelRes: Int) {
    OFF(R.string.tilt_action_off),
    MUTE(R.string.tilt_action_mute),
    TOGGLE_DETECTION(R.string.tilt_action_toggle),
}

data class ProfilePreset(
    val sensitivityG: Float,
    val cooldownMs: Float,
    val jerkThresholdGps: Float,
)

val ShakeProfile.preset: ProfilePreset
    get() = when (this) {
        ShakeProfile.STATIONARY -> ProfilePreset(sensitivityG = 1.3f, cooldownMs = 700f, jerkThresholdGps = 80f)
        ShakeProfile.WALKING -> ProfilePreset(sensitivityG = 2.0f, cooldownMs = 900f, jerkThresholdGps = 200f)
        ShakeProfile.TRANSIT -> ProfilePreset(sensitivityG = 2.4f, cooldownMs = 1000f, jerkThresholdGps = 260f)
        ShakeProfile.LYING -> ProfilePreset(sensitivityG = 1.6f, cooldownMs = 800f, jerkThresholdGps = 120f)
    }

/** يطبّق قيم الملف على الإعدادات الحالية. */
fun VeloSettings.withProfile(profile: ShakeProfile): VeloSettings {
    val p = profile.preset
    return copy(
        profile = profile,
        sensitivityG = p.sensitivityG,
        cooldownMs = p.cooldownMs,
        jerkThresholdGps = p.jerkThresholdGps,
    )
}

/**
 * نقطة توسّع للتبديل التلقائي بين الملفات لاحقاً (Activity Recognition مثلاً).
 * التنفيذ الحالي يدوي عبر VeloEngine.switchTo.
 */
interface ProfileSwitcher {
    val currentProfile: ShakeProfile
    fun switchTo(profile: ShakeProfile)
}
