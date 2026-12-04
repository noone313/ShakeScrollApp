package com.velo.engine

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.accessibilityservice.GestureDescription
import android.content.ComponentName
import android.content.Context
import android.graphics.Path
import android.provider.Settings
import android.view.KeyEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityEvent
import com.velo.data.VeloSettings

/**
 * ينفّذ السحب العمودي. في res/xml/accessibility_config.xml ضع:
 *   android:canPerformGestures="true"
 * ولا حاجة لاستقبال أحداث النوافذ (eventTypes="typeNone") لأننا نرسل إيماءات فقط.
 */
class VeloAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        instance = this
        val info = serviceInfo
        VeloDebug.d(
            "service connected: capabilityGestures=" +
                (info != null && info.capabilities and AccessibilityServiceInfo.CAPABILITY_CAN_PERFORM_GESTURES != 0) +
                " filterKeyEventsFlag=" +
                (info != null && info.flags and AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS != 0) +
                " flags=" + info?.flags,
        )
        VeloDebug.d("service listedEnabled=" + isEnabled(this))
        VeloEngine.onAccessibilityChanged(true)
    }
    override fun onUnbind(intent: android.content.Intent?): Boolean {
        VeloDebug.d("service unbound")
        instance = null; VeloEngine.onAccessibilityChanged(false); return super.onUnbind(intent)
    }
    override fun onDestroy() {
        VeloDebug.d("service destroyed")
        if (instance === this) instance = null
        super.onDestroy()
    }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    /** أزرار الصوت كبديل للهزة (يتطلب canRequestFilterKeyEvents في إعداد الخدمة). */
    override fun onKeyEvent(event: KeyEvent): Boolean =
        VeloEngine.handleVolumeKey(event.keyCode, event.action, event.repeatCount)

    /** next = سحب للأعلى (الفيديو التالي)، وإلا سحب للأسفل (السابق). يرجع false إن رُفضت الإيماءة. */
    fun swipe(next: Boolean, s: VeloSettings): Boolean {
        val dm = resources.displayMetrics
        val half = dm.heightPixels * (s.swipeDistancePct / 100f) / 2f
        val cx = dm.widthPixels / 2f
        val cy = dm.heightPixels / 2f
        val (fromY, toY) = if (next) (cy + half) to (cy - half) else (cy - half) to (cy + half)

        val path = Path().apply { moveTo(cx, fromY); lineTo(cx, toY) }
        val stroke = GestureDescription.StrokeDescription(path, 0, s.swipeDurationMs.toLong())
        VeloDebug.d(
            "swipe next=" + next + " screen=" + dm.widthPixels + "x" + dm.heightPixels +
                " from=(" + cx + "," + fromY + ") to=(" + cx + "," + toY + ")" +
                " durationMs=" + s.swipeDurationMs,
        )
        val queued = dispatchGesture(
            GestureDescription.Builder().addStroke(stroke).build(),
            object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    VeloDebug.d("dispatchGesture onCompleted")
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    VeloDebug.d("dispatchGesture onCancelled")
                }
            },
            null,
        )
        VeloDebug.d("dispatchGesture returned=" + queued)
        return queued
    }

    companion object {
        @Volatile var instance: VeloAccessibilityService? = null

        /** الحالة الفعلية من النظام، لا من حالة الذاكرة العابرة. */
        fun isEnabled(context: Context): Boolean {
            val expected = ComponentName(context, VeloAccessibilityService::class.java)

            // نفس المصدر الذي تعتمد عليه شاشة إعدادات النظام (مفاتيح الخدمة)
            val listed = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ).orEmpty()
            if (listed.split(':').any { ComponentName.unflattenFromString(it) == expected }) return true

            // احتياط لبعض الشركات التي لا تحدّث السلسلة باستمرار
            val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
                ?: return false
            return am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                .any { it.resolveInfo.serviceInfo.packageName == context.packageName }
        }
    }
}
