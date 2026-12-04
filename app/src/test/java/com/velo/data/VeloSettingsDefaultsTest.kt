package com.velo.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class VeloSettingsDefaultsTest {

    @Test
    fun `jerk filter is off by default`() {
        assertFalse(VeloSettings().jerkFilterEnabled)
    }

    @Test
    fun `direction detection is off by default`() {
        assertFalse(VeloSettings().directionEnabled)
    }

    @Test
    fun `swipe duration defaults to 250ms`() {
        assertEquals(250f, VeloSettings().swipeDurationMs, 0.01f)
    }
}
