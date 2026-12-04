package com.velo.engine.detection

data class CalibrationPeak(val g: Float, val jerk: Float)

data class CalibrationResult(val sensitivityG: Float, val jerkGps: Float)

enum class CalibrationError { TOO_SPREAD, TOO_WEAK }

sealed interface CalibrationOutcome {
    data class Success(val result: CalibrationResult) : CalibrationOutcome
    data class Failure(val error: CalibrationError) : CalibrationOutcome
}

/**
 * يحسب عتبتي التسارع والارتجاج من قمم هزات المستخدم:
 * العتبة = جزء من الوسيط + هامش أمان، مع رفض النتيجة إذا تباعدت القمم أو كانت ضعيفة.
 */
object CalibrationCalculator {
    const val SAMPLES = 5

    private const val SENSITIVITY_MARGIN = 0.65f
    private const val JERK_MARGIN = 0.6f
    private const val MIN_SENSITIVITY_G = 0.6f
    private const val MAX_SENSITIVITY_G = 4.0f
    private const val MIN_JERK_GPS = 40f
    private const val MAX_JERK_GPS = 800f
    private const val MAX_SPREAD_G = 0.5f
    private const val MAX_SPREAD_JERK = 0.75f

    /** requireJerk=false عند تعطيل فلتر الارتجاج: يُهمَل الارتجاج في القبول ويبقى اقتراح عتبته. */
    fun calculate(peaks: List<CalibrationPeak>, requireJerk: Boolean = true): CalibrationOutcome {
        if (peaks.size < SAMPLES) return CalibrationOutcome.Failure(CalibrationError.TOO_WEAK)

        val gs = peaks.map { it.g }
        val js = peaks.map { it.jerk }
        val medianG = median(gs)
        val medianJ = median(js)

        if (medianG < MIN_SENSITIVITY_G || (requireJerk && medianJ < MIN_JERK_GPS)) {
            return CalibrationOutcome.Failure(CalibrationError.TOO_WEAK)
        }

        val spreadG = (gs.max() - gs.min()) / medianG
        val spreadJ = (js.max() - js.min()) / medianJ
        if (spreadG > MAX_SPREAD_G || (requireJerk && spreadJ > MAX_SPREAD_JERK)) {
            return CalibrationOutcome.Failure(CalibrationError.TOO_SPREAD)
        }

        val sensitivity = (medianG * SENSITIVITY_MARGIN).coerceIn(MIN_SENSITIVITY_G, MAX_SENSITIVITY_G)
        val jerk = (medianJ * JERK_MARGIN).coerceIn(MIN_JERK_GPS, MAX_JERK_GPS)
        return CalibrationOutcome.Success(CalibrationResult(sensitivity, jerk))
    }

    private fun median(values: List<Float>): Float {
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2f
    }
}

/** يجمع قمم الهزات حتى يكتمل العدد ثم يحسب النتيجة. */
class CalibrationSession(
    val target: Int = CalibrationCalculator.SAMPLES,
    private val requireJerk: Boolean = true,
) {
    private val peaks = mutableListOf<CalibrationPeak>()

    val collected: Int get() = peaks.size

    /** يعيد null حتى يكتمل العدد، ثم نتيجة الحساب مرة واحدة. */
    fun add(g: Float, jerk: Float): CalibrationOutcome? {
        peaks += CalibrationPeak(g, jerk)
        return if (peaks.size >= target) CalibrationCalculator.calculate(peaks, requireJerk) else null
    }
}
