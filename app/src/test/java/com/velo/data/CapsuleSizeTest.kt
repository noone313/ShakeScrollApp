package com.velo.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CapsuleSizeTest {

    @Test
    fun `scales increase with size`() {
        assertTrue(CapsuleSize.SMALL.scale < CapsuleSize.MEDIUM.scale)
        assertTrue(CapsuleSize.MEDIUM.scale < CapsuleSize.LARGE.scale)
    }

    @Test
    fun `medium is the neutral scale`() {
        assertEquals(1.0f, CapsuleSize.MEDIUM.scale, 0.0001f)
    }
}
