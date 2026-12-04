package com.velo.engine.detection

import com.velo.data.VeloSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class ShakeProfilesTest {

    @Test
    fun `applying profile sets its preset values`() {
        val s = VeloSettings().withProfile(ShakeProfile.WALKING)
        assertEquals(ShakeProfile.WALKING, s.profile)
        assertEquals(2.0f, s.sensitivityG, 0.001f)
        assertEquals(900f, s.cooldownMs, 0.001f)
        assertEquals(200f, s.jerkThresholdGps, 0.001f)
    }

    @Test
    fun `applying profile keeps unrelated settings`() {
        val base = VeloSettings(swipeDistancePct = 40f, directionEnabled = false)
        val s = base.withProfile(ShakeProfile.LYING)
        assertEquals(40f, s.swipeDistancePct, 0.001f)
        assertEquals(false, s.directionEnabled)
    }
}
