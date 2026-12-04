package com.velo.engine

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/**
 * وضع الجيب: يوقف كشف الهز عندما يغطي شيء مستشعر القرب.
 * يُسجَّل فقط عند تفعيل وضع الجيب، ويُعطَّل تلقائياً إن لم يتوفر مستشعر.
 */
class ProximityGate(
    context: Context,
    private val onNearChanged: (Boolean) -> Unit,
) : SensorEventListener {

    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sensor = sm.getDefaultSensor(Sensor.TYPE_PROXIMITY)

    val available: Boolean get() = sensor != null

    fun start(): Boolean {
        val s = sensor ?: return false
        return sm.registerListener(this, s, SensorManager.SENSOR_DELAY_NORMAL)
    }

    fun stop() {
        sm.unregisterListener(this)
        onNearChanged(false)
    }

    override fun onSensorChanged(e: SensorEvent) {
        val max = sensor?.maximumRange ?: return
        onNearChanged(e.values[0] < max)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
