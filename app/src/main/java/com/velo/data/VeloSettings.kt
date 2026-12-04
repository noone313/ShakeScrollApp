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
    val directionEnabled: Boolean = true,
    val invertDirection: Boolean = false,
    val doubleShakeEnabled: Boolean = false,
    val doubleShakeWindowMs: Float = 400f,
    val jerkFilterEnabled: Boolean = true,
    val pocketModeEnabled: Boolean = false,
    val tiltEnabled: Boolean = false,
    val tiltLeftAction: TiltAction = TiltAction.OFF,
    val tiltRightAction: TiltAction = TiltAction.OFF,
)
