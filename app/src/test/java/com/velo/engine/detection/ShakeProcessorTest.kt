package com.velo.engine.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShakeProcessorTest {

    private fun cfg(
        sensitivity: Float = 1.5f,
        jerk: Float = 100f,
        cooldown: Long = 800L,
        jerkFilter: Boolean = false,
        direction: Boolean = true,
        invert: Boolean = false,
        doubleShake: Boolean = false,
        window: Long = 400L,
    ) = ShakeConfig(sensitivity, jerk, cooldown, jerkFilter, direction, invert, doubleShake, window)

    @Test
    fun `single shake commits next`() {
        val p = ShakeProcessor()
        val events = p.onSample(0L, 0f, 2f, 0f, 0L, cfg())

        assertTrue(events.any { it is ShakeEvent.Peak })
        val committed = events.filterIsInstance<ShakeEvent.Committed>().single()
        assertEquals(Gesture.NEXT, committed.gesture)
        assertFalse(committed.double)
    }

    @Test
    fun `downward shake commits previous`() {
        val p = ShakeProcessor()
        val committed = p.onSample(0L, 0f, -2f, 0f, 0L, cfg())
            .filterIsInstance<ShakeEvent.Committed>().single()
        assertEquals(Gesture.PREVIOUS, committed.gesture)
    }

    @Test
    fun `invert swaps direction`() {
        val p = ShakeProcessor()
        val committed = p.onSample(0L, 0f, -2f, 0f, 0L, cfg(invert = true))
            .filterIsInstance<ShakeEvent.Committed>().single()
        assertEquals(Gesture.NEXT, committed.gesture)
    }

    @Test
    fun `direction disabled always commits next`() {
        val p = ShakeProcessor()
        val committed = p.onSample(0L, 0f, -2f, 0f, 0L, cfg(direction = false))
            .filterIsInstance<ShakeEvent.Committed>().single()
        assertEquals(Gesture.NEXT, committed.gesture)
    }

    @Test
    fun `two shakes inside window commit previous`() {
        val c = cfg(doubleShake = true)
        val p = ShakeProcessor()
        val first = p.onSample(0L, 0f, 2f, 0f, 0L, c)
        assertTrue(first.none { it is ShakeEvent.Committed })

        p.onSample(100L, 0f, 0f, 0f, 100L, c) // هبوط يعيد التسليح

        val second = p.onSample(200L, 0f, 2f, 0f, 100L, c)
        val committed = second.filterIsInstance<ShakeEvent.Committed>().single()
        assertEquals(Gesture.PREVIOUS, committed.gesture)
        assertTrue(committed.double)
    }

    @Test
    fun `pending single commits after window expires`() {
        val c = cfg(doubleShake = true, window = 400L)
        val p = ShakeProcessor()
        p.onSample(0L, 0f, 2f, 0f, 0L, c)

        val out = p.tick(400L, c)
        val committed = out as ShakeEvent.Committed
        assertEquals(Gesture.NEXT, committed.gesture)
        assertFalse(committed.double)
    }

    @Test
    fun `peak inside cooldown is rejected`() {
        val c = cfg(cooldown = 800L)
        val p = ShakeProcessor()
        p.onSample(0L, 0f, 2f, 0f, 0L, c)
        p.onSample(100L, 0f, 0f, 0f, 100L, c) // إعادة تسليح

        val events = p.onSample(300L, 0f, 2f, 0f, 200L, c)
        assertTrue(events.any { it is ShakeEvent.Rejected })
        assertTrue(events.none { it is ShakeEvent.Committed })
    }

    @Test
    fun `hysteresis prevents duplicate while signal stays high`() {
        val c = cfg(cooldown = 800L)
        val p = ShakeProcessor()
        p.onSample(0L, 0f, 2f, 0f, 0L, c)

        val events = p.onSample(50L, 0f, 2.5f, 0f, 50L, c)
        assertTrue(events.isEmpty())
    }

    @Test
    fun `filter off commits a slow ramp above threshold`() {
        val c = cfg(sensitivity = 1.5f, jerk = 100f, jerkFilter = false)
        val p = ShakeProcessor()

        p.onSample(0L, 0f, 0.6f, 0f, 0L, c)
        p.onSample(100L, 0f, 1.2f, 0f, 100L, c)
        val events = p.onSample(200L, 0f, 1.8f, 0f, 100L, c) // jerk ~6 g/s فقط

        assertTrue(events.any { it is ShakeEvent.Peak })
        assertTrue(events.any { it is ShakeEvent.Committed })
    }

    @Test
    fun `filter on rejects a slow ramp above threshold`() {
        val c = cfg(sensitivity = 1.5f, jerk = 100f, jerkFilter = true)
        val p = ShakeProcessor()

        p.onSample(0L, 0f, 0.6f, 0f, 0L, c)
        p.onSample(100L, 0f, 1.2f, 0f, 100L, c)
        val events = p.onSample(200L, 0f, 1.8f, 0f, 100L, c) // jerk ~6 g/s فقط

        assertTrue(events.none { it is ShakeEvent.Peak })
        assertTrue(events.none { it is ShakeEvent.Committed })
    }

    @Test
    fun `smooth motion is rejected while sharp motion is accepted`() {
        val c = cfg(sensitivity = 1.5f, jerk = 100f, jerkFilter = true)
        val p = ShakeProcessor()

        assertTrue(p.onSample(0L, 0f, 0.1f, 0f, 0L, c).isEmpty())
        assertTrue(p.onSample(50L, 0f, 0.5f, 0f, 50L, c).isEmpty())
        assertTrue(p.onSample(100L, 0f, 1.0f, 0f, 50L, c).isEmpty())
        assertTrue(p.onSample(150L, 0f, 1.6f, 0f, 50L, c).isEmpty()) // تجاوز العتبة لكن بجيرك منخفض

        val strong = p.onSample(160L, 0f, 2.8f, 0f, 10L, c)
        assertTrue(strong.any { it is ShakeEvent.Peak })
        assertTrue(strong.any { it is ShakeEvent.Committed })
    }
}
