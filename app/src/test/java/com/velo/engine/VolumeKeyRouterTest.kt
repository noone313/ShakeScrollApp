package com.velo.engine

import com.velo.engine.detection.Gesture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VolumeKeyRouterTest {

    private fun decide(
        key: Int,
        action: Int,
        repeat: Int = 0,
        enabled: Boolean = true,
        scopeActive: Boolean = true,
        inCall: Boolean = false,
    ) = VolumeKeyRouter.decide(key, action, repeat, enabled, scopeActive, inCall)

    @Test
    fun `volume up press maps to previous and is consumed`() {
        val d = decide(VolumeKeys.KEY_VOLUME_UP, VolumeKeys.ACTION_DOWN)
        assertEquals(Gesture.PREVIOUS, d.gesture)
        assertTrue(d.consume)
    }

    @Test
    fun `volume down press maps to next and is consumed`() {
        val d = decide(VolumeKeys.KEY_VOLUME_DOWN, VolumeKeys.ACTION_DOWN)
        assertEquals(Gesture.NEXT, d.gesture)
        assertTrue(d.consume)
    }

    @Test
    fun `disabled does not consume or act`() {
        val d = decide(VolumeKeys.KEY_VOLUME_UP, VolumeKeys.ACTION_DOWN, enabled = false)
        assertNull(d.gesture)
        assertFalse(d.consume)
    }

    @Test
    fun `out of scope does not consume or act`() {
        val d = decide(VolumeKeys.KEY_VOLUME_DOWN, VolumeKeys.ACTION_DOWN, scopeActive = false)
        assertNull(d.gesture)
        assertFalse(d.consume)
    }

    @Test
    fun `during a call keys are left to the system`() {
        val d = decide(VolumeKeys.KEY_VOLUME_UP, VolumeKeys.ACTION_DOWN, inCall = true)
        assertNull(d.gesture)
        assertFalse(d.consume)
    }

    @Test
    fun `repeated presses are ignored but consumed`() {
        val d = decide(VolumeKeys.KEY_VOLUME_UP, VolumeKeys.ACTION_DOWN, repeat = 3)
        assertNull(d.gesture)
        assertTrue(d.consume)
    }

    @Test
    fun `matching key up is consumed without action`() {
        val d = decide(VolumeKeys.KEY_VOLUME_DOWN, VolumeKeys.ACTION_UP)
        assertNull(d.gesture)
        assertTrue(d.consume)
    }

    @Test
    fun `non volume keys are never consumed`() {
        val d = decide(26, VolumeKeys.ACTION_DOWN) // KEYCODE_POWER
        assertNull(d.gesture)
        assertFalse(d.consume)
    }
}
