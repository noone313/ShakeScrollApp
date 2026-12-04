package com.velo.engine

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlin.math.sqrt

sealed interface ShakeResult {
    val g: Float
    data class Accepted(override val g: Float) : ShakeResult
    data class Rejected(override val g: Float, val reason: String) : ShakeResult
}

/**
 * يكتشف الهزة ويطبق فترة التهدئة.
 * - يفضّل LINEAR_ACCELERATION (بدون الجاذبية)، وإلا يطرح 1g من القراءة الخام.
 * - Hysteresis: لا يُحتسب هزة جديدة حتى تنزل القراءة تحت 60% من العتبة، فلا تتكرر هزة واحدة عدة مرات.
 */
class ShakeDetector(
    context: Context,
    private val thresholdG: () -> Float,
    private val cooldownMs: () -> Long,
    private val onSample: (Float) -> Unit,
    private val onShake: (ShakeResult) -> Unit,
) : SensorEventListener {

    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val linear = sm.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    private val raw = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var armed = true
    private var lastAcceptedAt = 0L
    private var sampleTick = 0

    /** false إن لم يوجد أي مستشعر تسارع. */
    fun start(): Boolean {
        val s = linear ?: raw ?: return false
        return sm.registerListener(this, s, SensorManager.SENSOR_DELAY_GAME)
    }

    fun stop() = sm.unregisterListener(this)

    val cooldownRemainingFraction: Float
        get() {
            val total = cooldownMs().coerceAtLeast(MIN_COOLDOWN_MS)
            val passed = SystemClock.elapsedRealtime() - lastAcceptedAt
            return (1f - passed.toFloat() / total).coerceIn(0f, 1f)
        }

    override fun onSensorChanged(e: SensorEvent) {
        val (x, y, z) = e.values
        var g = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
        if (e.sensor.type == Sensor.TYPE_ACCELEROMETER) g = kotlin.math.abs(g - 1f)

        if (++sampleTick % 3 == 0) onSample(g)   // تخفيف المعدل للموجة (~20Hz)

        val th = thresholdG()
        val now = SystemClock.elapsedRealtime()
        val cooldown = cooldownMs().coerceAtLeast(MIN_COOLDOWN_MS)

        // إن انتهت التهدئة تُعاد التسليح حتى بدون هبوط القراءة (للهزات المتتالية أثناء الحركة)
        if (!armed && now - lastAcceptedAt >= cooldown) armed = true
        if (g < th * 0.6f) { armed = true; return }
        if (!armed || g < th) return
        armed = false

        if (now - lastAcceptedAt < cooldown) {
            onShake(ShakeResult.Rejected(g, "cooldown"))
        } else {
            lastAcceptedAt = now
            onShake(ShakeResult.Accepted(g))
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object { const val MIN_COOLDOWN_MS = 500L }
}
