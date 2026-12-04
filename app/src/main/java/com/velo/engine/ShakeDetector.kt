package com.velo.engine

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener

/**
 * Android wrapper around the pure [ShakeDetectorLogic]. Listens to the accelerometer and
 * invokes the provided callbacks on the sensor thread.
 */
class ShakeDetector(
    private val onAccelerationChanged: (Float) -> Unit = {},
    private val onShakeDetected: (ScrollDirection) -> Unit
) : SensorEventListener {

    private val logic = ShakeDetectorLogic()

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val values = event.values
            ?: return
        // SensorEvent.timestamp is nanoseconds; convert to milliseconds for the logic clock.
        val timestampMs = event.timestamp / 1_000_000
        val shakeEvent = logic.onSensorValues(values[0], values[1], values[2], timestampMs)
        onAccelerationChanged(logic.lastNetAcceleration)
        if (shakeEvent is ShakeEvent.Detected) {
            onShakeDetected(shakeEvent.direction)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
        // No-op.
    }

    fun updateConfig(threshold: Float, cooldownMs: Long) {
        logic.updateConfig(threshold, cooldownMs)
    }

    fun reset() {
        logic.reset()
    }
}
