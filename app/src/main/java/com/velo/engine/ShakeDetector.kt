package com.velo.engine

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import com.velo.engine.detection.ShakeConfig
import com.velo.engine.detection.ShakeEvent
import com.velo.engine.detection.ShakeProcessor
import kotlin.math.sqrt

/**
 * طبقة المستشعر فقط: تختار LINEAR_ACCELERATION، وإن لم يتوفر تستخدم الخام
 * مع مرشح تمرير عالٍ (طرح جاذبية متتبَّعة). كل منطق القرار في ShakeProcessor.
 */
class ShakeDetector(
    context: Context,
    private val config: () -> ShakeConfig,
    private val onSample: (Float) -> Unit,
    private val onEvents: (List<ShakeEvent>) -> Unit,
) : SensorEventListener {

    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val linear = sm.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    private val raw = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val processor = ShakeProcessor()
    private val gravity = FloatArray(3)
    private var gravityInit = false

    private var lastTimestampNs = 0L
    private var sampleTick = 0

    @Volatile
    private var paused = false

    @Volatile
    private var suppressUntilMs = 0L

    /** false إن لم يوجد أي مستشعر تسارع. */
    fun start(): Boolean {
        val s = linear ?: raw ?: return false
        return sm.registerListener(this, s, SensorManager.SENSOR_DELAY_GAME)
    }

    fun stop() = sm.unregisterListener(this)

    fun setPaused(value: Boolean) {
        if (paused == value) return
        paused = value
        if (value) processor.reset()
    }

    /** تجاهل العينات مدة قصيرة بعد التغذية الراجعة حتى لا يُحتسب اهتزاز الجهاز هزة. */
    fun suppressFor(millis: Long) {
        suppressUntilMs = SystemClock.elapsedRealtime() + millis
    }

    override fun onSensorChanged(e: SensorEvent) {
        if (paused || SystemClock.elapsedRealtime() < suppressUntilMs) return

        val dtMs = if (lastTimestampNs == 0L) 0L
        else ((e.timestamp - lastTimestampNs) / 1_000_000L).coerceIn(0L, 200L)
        lastTimestampNs = e.timestamp
        val timeMs = e.timestamp / 1_000_000L

        val a = linearAcceleration(e)

        val cfg = config()
        val events = ArrayList<ShakeEvent>(2)
        processor.tick(timeMs, cfg)?.let(events::add)
        events += processor.onSample(timeMs, a[0], a[1], a[2], dtMs, cfg)
        if (events.isNotEmpty()) onEvents(events)

        if (++sampleTick % 3 == 0) onSample(sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]))
    }

    private fun linearAcceleration(e: SensorEvent): FloatArray {
        val v = e.values
        val out = FloatArray(3)
        if (e.sensor.type == Sensor.TYPE_LINEAR_ACCELERATION) {
            for (i in 0..2) out[i] = v[i] / SensorManager.GRAVITY_EARTH
            return out
        }
        val g = FloatArray(3) { v[it] / SensorManager.GRAVITY_EARTH }
        if (!gravityInit) {
            g.copyInto(gravity)
            gravityInit = true
        }
        for (i in 0..2) {
            gravity[i] += (g[i] - gravity[i]) * GRAVITY_ALPHA
            out[i] = g[i] - gravity[i]
        }
        return out
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private companion object {
        /** كلما صغرت زاد تتبع الجاذبية وبطؤ انتظام الإشارة الخطية. */
        const val GRAVITY_ALPHA = 0.08f
    }
}
