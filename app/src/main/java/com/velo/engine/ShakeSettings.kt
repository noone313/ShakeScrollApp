package com.velo.engine

/** User-configurable shake/scroll settings persisted in DataStore Preferences.
 *  Minimum cooldown is enforced everywhere (800 ms). */
data class ShakeSettings(
    val shakeThreshold: Float = 2.0f,
    val cooldownMs: Long = 1000L.coerceAtLeast(800L),
    val scrollDistanceRatio: Float = 0.72f,
    val scrollDurationMs: Long = 300L
) {
    fun withCooldownMs(cooldownMs: Long) = copy(cooldownMs = cooldownMs.coerceAtLeast(800L))
}
