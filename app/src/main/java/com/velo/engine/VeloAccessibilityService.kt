package com.velo.engine

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import com.velo.ui.settings.VeloSettings

/**
 * ينفّذ السحب العمودي. في res/xml/accessibility_config.xml ضع:
 *   android:canPerformGestures="true"
 * ولا حاجة لاستقبال أحداث النوافذ (eventTypes="typeNone") لأننا نرسل إيماءات فقط.
 */
class VeloAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() { instance = this; VeloEngine.onAccessibilityChanged(true) }
    override fun onUnbind(intent: android.content.Intent?): Boolean {
        instance = null; VeloEngine.onAccessibilityChanged(false); return super.onUnbind(intent)
    }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    /** next = سحب للأعلى (الفيديو التالي)، وإلا سحب للأسفل (السابق). يرجع false إن رُفضت الإيماءة. */
    fun swipe(next: Boolean, s: VeloSettings): Boolean {
        val dm = resources.displayMetrics
        val half = dm.heightPixels * (s.swipeDistancePct / 100f) / 2f
        val cx = dm.widthPixels / 2f
        val cy = dm.heightPixels / 2f
        val (fromY, toY) = if (next) (cy + half) to (cy - half) else (cy - half) to (cy + half)

        val path = Path().apply { moveTo(cx, fromY); lineTo(cx, toY) }
        val stroke = GestureDescription.StrokeDescription(path, 0, s.swipeDurationMs.toLong())
        return dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    companion object { @Volatile var instance: VeloAccessibilityService? = null }
}
