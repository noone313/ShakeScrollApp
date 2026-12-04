package com.velo.engine

import kotlin.math.sqrt

/** Result of a single sensor sample passed through the shake decision logic. */
sealed class ShakeEvent {
    object None : ShakeEvent()
    data class Detected(val direction: ScrollDirection) : ShakeEvent()
}

/**
 * Pure shake-detection decision logic. No Android dependencies, so it can be unit tested
 * directly by feeding sensor samples and timestamps.
 *
 * Behavior:
 * - A shake is reported only after two threshold crossings within [shakeWindowMs] (hysteresis).
 * - After a detection, [cooldownMs] (always >= 800 ms) must elapse before another detection.
 * - Direction is always [ScrollDirection.NEXT] (shake triggers next only).
 */
class ShakeDetectorLogic(
    private var threshold: Float = 2.0f,
    private var shakeWindowMs: Long = 500L,
    private var cooldownMs: Long = 1000L.coerceAtLeast(800L)
) {
    private val gravity = FloatArray(3)
    private var isGravityInitialized = false
    private val alpha = 0.8f

    private var lastPeakTime = 0L
    private var peakCount = 0
    private var lastTriggerTime = 0L
    private var isAboveThreshold = false

    /** The most recent linear net acceleration (m/s²) computed by the last sample. */
    var lastNetAcceleration: Float = 0f
        private set

    fun updateConfig(threshold: Float, cooldownMs: Long) {
        this.threshold = threshold
        this.cooldownMs = cooldownMs.coerceAtLeast(800L)
    }

    /**
     * Feed one accelerometer sample. Returns [ShakeEvent.Detected] when a shake is confirmed.
     * @param timestampMs monotonically increasing time in milliseconds.
     */
    fun onSensorValues(x: Float, y: Float, z: Float, timestampMs: Long): ShakeEvent {
        if (!isGravityInitialized) {
            gravity[0] = x
            gravity[1] = y
            gravity[2] = z
            isGravityInitialized = true
            lastNetAcceleration = 0f
            return ShakeEvent.None
        }

        gravity[0] = alpha * gravity[0] + (1 - alpha) * x
        gravity[1] = alpha * gravity[1] + (1 - alpha) * y
        gravity[2] = alpha * gravity[2] + (1 - alpha) * z

        val linearX = x - gravity[0]
        val linearY = y - gravity[1]
        val linearZ = z - gravity[2]
        lastNetAcceleration = sqrt(linearX * linearX + linearY * linearY + linearZ * linearZ).toFloat()

        // Cooldown: reject anything within the minimum cooldown (>= 800 ms).
        if (timestampMs - lastTriggerTime < cooldownMs.coerceAtLeast(800L)) {
            return ShakeEvent.None
        }

        if (lastNetAcceleration >= threshold) {
            if (!isAboveThreshold) {
                isAboveThreshold = true
                if (timestampMs - lastPeakTime > shakeWindowMs) {
                    peakCount = 1
                } else {
                    peakCount++
                }
                lastPeakTime = timestampMs

                if (peakCount >= 2) {
                    peakCount = 0
                    lastTriggerTime = timestampMs
                    return ShakeEvent.Detected(ScrollDirection.NEXT)
                }
            }
        } else if (lastNetAcceleration < threshold * 0.6f) {
            isAboveThreshold = false
        }

        return ShakeEvent.None
    }

    fun reset() {
        isGravityInitialized = false
        peakCount = 0
        lastPeakTime = 0L
        isAboveThreshold = false
        lastTriggerTime = 0L
        lastNetAcceleration = 0f
    }
}
