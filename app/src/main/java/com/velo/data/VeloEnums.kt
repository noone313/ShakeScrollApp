package com.velo.data

import androidx.annotation.StringRes
import com.velo.R

enum class HapticStrength(@StringRes val labelRes: Int) {
    LIGHT(R.string.haptic_light),
    MEDIUM(R.string.haptic_medium),
}

enum class VolumeKeyScope(@StringRes val labelRes: Int) {
    SERVICE(R.string.volume_scope_service),
    CAPSULE(R.string.volume_scope_capsule),
}

enum class CapsuleTheme(@StringRes val labelRes: Int) {
    DEFAULT(R.string.capsule_theme_default),
    DARK(R.string.capsule_theme_dark),
    LIGHT(R.string.capsule_theme_light),
    CUSTOM(R.string.capsule_theme_custom),
}

enum class CapsuleSize(@StringRes val labelRes: Int, val scale: Float) {
    SMALL(R.string.capsule_size_small, 0.85f),
    MEDIUM(R.string.capsule_size_medium, 1.0f),
    LARGE(R.string.capsule_size_large, 1.2f),
}
