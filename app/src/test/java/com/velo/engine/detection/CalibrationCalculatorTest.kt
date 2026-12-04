package com.velo.engine.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalibrationCalculatorTest {

    private val consistentPeaks = listOf(
        CalibrationPeak(1.8f, 210f),
        CalibrationPeak(2.0f, 200f),
        CalibrationPeak(2.1f, 220f),
        CalibrationPeak(1.9f, 205f),
        CalibrationPeak(2.0f, 215f),
    )

    @Test
    fun `consistent peaks produce suggested thresholds`() {
        val outcome = CalibrationCalculator.calculate(consistentPeaks)
        assertTrue(outcome is CalibrationOutcome.Success)
        val result = (outcome as CalibrationOutcome.Success).result
        assertEquals(1.3f, result.sensitivityG, 0.001f)   // 2.0 * 0.65
        assertEquals(126f, result.jerkGps, 0.001f)        // 210 * 0.6
    }

    @Test
    fun `jerk spread is ignored when jerk filter is off`() {
        val peaks = listOf(
            CalibrationPeak(1.9f, 40f),
            CalibrationPeak(2.0f, 600f),
            CalibrationPeak(2.1f, 90f),
            CalibrationPeak(1.95f, 500f),
            CalibrationPeak(2.05f, 300f),
        )
        assertEquals(
            CalibrationOutcome.Failure(CalibrationError.TOO_SPREAD),
            CalibrationCalculator.calculate(peaks, requireJerk = true),
        )
        val outcome = CalibrationCalculator.calculate(peaks, requireJerk = false)
        assertTrue(outcome is CalibrationOutcome.Success)
        assertEquals(1.3f, (outcome as CalibrationOutcome.Success).result.sensitivityG, 0.001f)
    }

    @Test
    fun `weak jerk is ignored when jerk filter is off`() {
        val peaks = List(5) { CalibrationPeak(2.0f, 10f) }
        assertEquals(
            CalibrationOutcome.Failure(CalibrationError.TOO_WEAK),
            CalibrationCalculator.calculate(peaks, requireJerk = true),
        )
        val outcome = CalibrationCalculator.calculate(peaks, requireJerk = false)
        assertEquals(1.3f, (outcome as CalibrationOutcome.Success).result.sensitivityG, 0.001f)
    }

    @Test
    fun `sensitivity spread is still rejected when jerk filter is off`() {
        val peaks = listOf(
            CalibrationPeak(1.0f, 50f),
            CalibrationPeak(1.2f, 600f),
            CalibrationPeak(1.3f, 90f),
            CalibrationPeak(3.0f, 500f),
            CalibrationPeak(1.2f, 300f),
        )
        assertEquals(
            CalibrationOutcome.Failure(CalibrationError.TOO_SPREAD),
            CalibrationCalculator.calculate(peaks, requireJerk = false),
        )
    }

    @Test
    fun `spread out peaks are rejected`() {
        val outcome = CalibrationCalculator.calculate(
            listOf(
                CalibrationPeak(1.0f, 200f),
                CalibrationPeak(1.2f, 205f),
                CalibrationPeak(1.3f, 210f),
                CalibrationPeak(3.0f, 200f),
                CalibrationPeak(1.2f, 205f),
            )
        )
        assertEquals(CalibrationOutcome.Failure(CalibrationError.TOO_SPREAD), outcome)
    }

    @Test
    fun `weak peaks are rejected`() {
        val outcome = CalibrationCalculator.calculate(
            listOf(
                CalibrationPeak(0.4f, 90f),
                CalibrationPeak(0.45f, 95f),
                CalibrationPeak(0.42f, 92f),
                CalibrationPeak(0.44f, 94f),
                CalibrationPeak(0.41f, 91f),
            )
        )
        assertEquals(CalibrationOutcome.Failure(CalibrationError.TOO_WEAK), outcome)
    }

    @Test
    fun `result is clamped to allowed bounds`() {
        val outcome = CalibrationCalculator.calculate(
            List(5) { CalibrationPeak(8f, 2000f) }
        ) as CalibrationOutcome.Success
        assertEquals(4.0f, outcome.result.sensitivityG, 0.001f)
        assertEquals(800f, outcome.result.jerkGps, 0.001f)
    }

    @Test
    fun `not enough peaks fail`() {
        val outcome = CalibrationCalculator.calculate(consistentPeaks.take(4))
        assertEquals(CalibrationOutcome.Failure(CalibrationError.TOO_WEAK), outcome)
    }
}
