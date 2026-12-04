package com.velo.ui.settings

import android.content.Context

/** حفظ إعدادات Velo محليًا حتى تبقى بعد إغلاق التطبيق وإعادة فتحه. */
object SettingsStore {
    private const val PREFS = "velo_prefs"
    private const val KEY_SENSITIVITY = "sensitivity_g"
    private const val KEY_COOLDOWN = "cooldown_ms"
    private const val KEY_DISTANCE = "swipe_distance_pct"
    private const val KEY_DURATION = "swipe_duration_ms"

    fun load(context: Context): VeloSettings {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val d = VeloSettings()
        return VeloSettings(
            sensitivityG = p.getFloat(KEY_SENSITIVITY, d.sensitivityG),
            cooldownMs = p.getFloat(KEY_COOLDOWN, d.cooldownMs),
            swipeDistancePct = p.getFloat(KEY_DISTANCE, d.swipeDistancePct),
            swipeDurationMs = p.getFloat(KEY_DURATION, d.swipeDurationMs),
        )
    }

    fun save(context: Context, s: VeloSettings) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putFloat(KEY_SENSITIVITY, s.sensitivityG)
            .putFloat(KEY_COOLDOWN, s.cooldownMs)
            .putFloat(KEY_DISTANCE, s.swipeDistancePct)
            .putFloat(KEY_DURATION, s.swipeDurationMs)
            .apply()
    }
}
