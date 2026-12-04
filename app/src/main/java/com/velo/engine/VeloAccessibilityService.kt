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
        VeloEngine.syncAccessibility(this)
    }
    override fun onUnbind(intent: android.content.Intent?): Boolean {
        // قد يصل unbind لنسخة قديمة بعد اتصال نسخة أحدث؛ لا تمسح الأحدث
        if (instance === this) { instance = null; VeloEngine.syncAccessibility(this) }
        return super.onUnbind(intent)
    }
    override fun onDestroy() {
        if (instance === this) { instance = null; VeloEngine.syncAccessibility(this) }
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
        return dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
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
