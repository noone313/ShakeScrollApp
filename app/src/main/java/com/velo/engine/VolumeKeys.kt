package com.velo.engine

import com.velo.engine.detection.Gesture

/**
 * منطق خالص لأزرار الصوت (بلا Android) حتى يمكن اختباره.
 * القيم تطابق KeyEvent: KEYCODE_VOLUME_UP=24, DOWN=25، ACTION_DOWN=0, ACTION_UP=1.
 */
object VolumeKeys {
    const val KEY_VOLUME_UP = 24
    const val KEY_VOLUME_DOWN = 25
    const val ACTION_DOWN = 0
    const val ACTION_UP = 1
}

data class VolumeKeyDecision(val gesture: Gesture?, val consume: Boolean)

object VolumeKeyRouter {

    /**
     * - معطّل/خارج النطاق/أثناء مكالمة: لا استهلاك ولا إجراء.
     * - ضغطة أولى: رفع=السابق، خفض=التالي، والزر يُستهلك.
     * - التكرار (repeatCount>0) و ACTION_UP: يُستهلكان دون إجراء.
     */
    fun decide(
        keyCode: Int,
        action: Int,
        repeatCount: Int,
        enabled: Boolean,
        scopeActive: Boolean,
        inCall: Boolean,
    ): VolumeKeyDecision {
        val isVolumeKey = keyCode == VolumeKeys.KEY_VOLUME_UP || keyCode == VolumeKeys.KEY_VOLUME_DOWN
        if (!isVolumeKey) return VolumeKeyDecision(null, false)
        if (!enabled || !scopeActive || inCall) return VolumeKeyDecision(null, false)

        if (action == VolumeKeys.ACTION_DOWN && repeatCount == 0) {
            val gesture = when (keyCode) {
                VolumeKeys.KEY_VOLUME_UP -> Gesture.PREVIOUS
                else -> Gesture.NEXT
            }
            return VolumeKeyDecision(gesture, true)
        }
        return VolumeKeyDecision(null, true)
    }
}
