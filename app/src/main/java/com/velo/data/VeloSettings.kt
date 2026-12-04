package com.velo.data

import com.velo.engine.detection.ShakeProfile
import com.velo.engine.detection.TiltAction

data class VeloSettings(
    val sensitivityG: Float = 1.5f,          // عتبة الهز (g)
    val jerkThresholdGps: Float = 80f,       // عتبة الارتجاج (g/s)
    val cooldownMs: Float = 800f,            // الحد الأدنى 500
    val swipeDistancePct: Float = 55f,       // % من ارتفاع الشاشة
    val swipeDurationMs: Float = 180f,
    val profile: ShakeProfile = ShakeProfile.STATIONARY,
    val directionEnabled: Boolean = false,
    val invertDirection: Boolean = false,
    val doubleShakeEnabled: Boolean = false,
    val doubleShakeWindowMs: Float = 400f,
    val jerkFilterEnabled: Boolean = false,
    val pocketModeEnabled: Boolean = false,
    val tiltEnabled: Boolean = false,
    val tiltLeftAction: TiltAction = TiltAction.OFF,
    val tiltRightAction: TiltAction = TiltAction.OFF,
    // المرحلة 2: التغذية الراجعة
    val hapticEnabled: Boolean = true,
    val hapticStrength: HapticStrength = HapticStrength.LIGHT,
    val soundEnabled: Boolean = false,
    // أزرار الصوت
    val volumeKeysEnabled: Boolean = false,
    val volumeKeyScope: VolumeKeyScope = VolumeKeyScope.SERVICE,
    // الكبسولة
    val capsuleSize: CapsuleSize = CapsuleSize.MEDIUM,
    val capsuleOpacity: Float = 1.0f,
    val autoHideEnabled: Boolean = false,
    val autoHideMs: Float = 5000f,
    val capsuleTheme: CapsuleTheme = CapsuleTheme.DEFAULT,
    val customColorArgb: Int = 0xFF4D8BFF.toInt(),
)
