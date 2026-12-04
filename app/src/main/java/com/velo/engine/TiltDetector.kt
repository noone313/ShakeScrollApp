package com.velo.engine

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs

/**
 * يكشف إمالة الهاتف يميناً/يساراً من مستشعر الجاذبية (TYPE_GRAVITY).
 * يُسجَّل فقط عند تفعيل ميزة الميل، ويُعطَّل إن لم يتوفر المستشعر.
 * side = +1 يمين، -1 يسار.
 */
class TiltDetector(
    context: Context,
    private val onTilt: (Int) -> Unit,
) : SensorEventListener {

    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sensor = sm.getDefaultSensor(Sensor.TYPE_GRAVITY)

    val available: Boolean get() = sensor != null

    private var armed = true
    private var side = 0
    private var sideSince = 0L

    fun start(): Boolean {
        val s = sensor ?: return false
        return sm.registerListener(this, s, SensorManager.SENSOR_DELAY_UI)
    }

    fun stop() = sm.unregisterListener(this)

    override fun onSensorChanged(e: SensorEvent) {
        val x = e.values[0] / SensorManager.GRAVITY_EARTH
        val now = e.timestamp / 1_000_000L
        val current = when {
            x > TILT_G -> 1
            x < -TILT_G -> -1
            else -> 0
        }
        if (current == 0) {
            if (abs(x) < RETURN_G) armed = true
            side = 0
            sideSince = 0L
            return
        }
        if (!armed) return
        if (current != side) {
            side = current
            sideSince = now
        }
        if (now - sideSince >= HOLD_MS) {
            armed = false
            side = 0
            sideSince = 0L
            onTilt(current)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private companion object {
        const val TILT_G = 0.55f     // ~33 درجة
        const val RETURN_G = 0.25f   // العودة قرب الوضع الرأسي
        const val HOLD_MS = 300L
    }
}
