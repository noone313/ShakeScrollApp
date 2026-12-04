package com.velo.data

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
}
