package com.velo.engine.detection

import kotlin.math.abs
import kotlin.math.sqrt

enum class Gesture { NEXT, PREVIOUS }

enum class RejectReason { COOLDOWN }

sealed interface ShakeEvent {
    /** كل قمة مرشحة (بعد عتبة التسارع ومرشح الارتجاج) — تُستخدم أيضاً للمعايرة. */
    data class Peak(val g: Float, val jerk: Float, val up: Boolean) : ShakeEvent

    /** إيماءة مُنفَّذة فعلاً بعد التهدئة/تجميع الهزة المزدوجة. */
    data class Committed(val gesture: Gesture, val double: Boolean, val g: Float) : ShakeEvent

    data class Rejected(val g: Float, val reason: RejectReason) : ShakeEvent
}

data class ShakeConfig(
    val sensitivityG: Float,
    val jerkThresholdGps: Float,
    val cooldownMs: Long,
    val jerkFilterEnabled: Boolean,
    val directionEnabled: Boolean,
    val invertDirection: Boolean,
    val doubleShakeEnabled: Boolean,
    val doubleShakeWindowMs: Long,
)

/**
 * آلة حالة خالصة (بلا Android) تُحوّل عينات التسارع الخطي بوحدة g إلى أحداث:
 * - قمة = تجاوز عتبة التسارع + عتبة الارتجاج (jerk) إن فُعّل المرشح.
 * - hysteresis: لا قمة جديدة حتى تهبط القراءة تحت 60% من العتبة أو تنتهي التهدئة.
 * - الهزة المزدوجة: تُؤجَّل المفردة حتى انتهاء النافذة لتفادي تنفيذ "التالي" قبل معرفة أنها مزدوجة.
 */
class ShakeProcessor {

    private var prevX = 0f
    private var prevY = 0f
    private var prevZ = 0f
    private var hasPrev = false

    private var armed = true
    private var lastPeakAt = 0L
    private var lastCommitAt = Long.MIN_VALUE / 4
    private var pending = false
    private var pendingAt = 0L
    private var pendingG = 0f
    private var pendingUp = true

    fun reset() {
        hasPrev = false
        armed = true
        lastPeakAt = 0L
        lastCommitAt = Long.MIN_VALUE / 4
        pending = false
        pendingAt = 0L
        pendingG = 0f
        pendingUp = true
    }

    fun onSample(timeMs: Long, x: Float, y: Float, z: Float, dtMs: Long, cfg: ShakeConfig): List<ShakeEvent> {
        val out = ArrayList<ShakeEvent>(2)
        expirePending(timeMs, cfg)?.let(out::add)

        val g = sqrt(x * x + y * y + z * z)
        val jerk = if (!hasPrev || dtMs <= 0L) {
            0f
        } else {
            val dx = x - prevX
            val dy = y - prevY
            val dz = z - prevZ
            sqrt(dx * dx + dy * dy + dz * dz) / (dtMs / 1000f)
        }
        prevX = x; prevY = y; prevZ = z; hasPrev = true

        val th = cfg.sensitivityG
        if (g < th * 0.6f) armed = true
        if (!armed && timeMs - lastPeakAt >= cfg.cooldownMs) armed = true
        if (!armed || g < th) return out
        if (cfg.jerkFilterEnabled && jerk < cfg.jerkThresholdGps) return out

        armed = false
        lastPeakAt = timeMs
        val up = upDirection(x, y, z)
        out += ShakeEvent.Peak(g, jerk, up)

        if (cfg.doubleShakeEnabled) {
            when {
                pending -> {
                    pending = false
                    lastCommitAt = timeMs
                    out += ShakeEvent.Committed(Gesture.PREVIOUS, double = true, g = g)
                }
                timeMs - lastCommitAt >= cfg.cooldownMs -> {
                    pending = true
                    pendingAt = timeMs
                    pendingG = g
                    pendingUp = up
                }
                else -> out += ShakeEvent.Rejected(g, RejectReason.COOLDOWN)
            }
        } else {
            if (timeMs - lastCommitAt >= cfg.cooldownMs) {
                lastCommitAt = timeMs
                out += ShakeEvent.Committed(singleGesture(up, cfg), double = false, g = g)
            } else {
                out += ShakeEvent.Rejected(g, RejectReason.COOLDOWN)
            }
        }
        return out
    }

    /** يُستدعى دورياً لتنفيذ الهزة المفردة المؤجلة عند انتهاء نافذة المزدوجة. */
    fun tick(timeMs: Long, cfg: ShakeConfig): ShakeEvent? = expirePending(timeMs, cfg)

    private fun expirePending(timeMs: Long, cfg: ShakeConfig): ShakeEvent? {
        if (!pending || timeMs - pendingAt < cfg.doubleShakeWindowMs) return null
        pending = false
        lastCommitAt = timeMs
        return ShakeEvent.Committed(singleGesture(pendingUp, cfg), double = false, g = pendingG)
    }

    private fun singleGesture(up: Boolean, cfg: ShakeConfig): Gesture {
        if (!cfg.directionEnabled) return Gesture.NEXT
        val isUp = if (cfg.invertDirection) !up else up
        return if (isUp) Gesture.NEXT else Gesture.PREVIOUS
    }

    private fun upDirection(x: Float, y: Float, z: Float): Boolean {
        val ax = abs(x); val ay = abs(y); val az = abs(z)
        val dominant = when {
            ax >= ay && ax >= az -> x
            ay >= az -> y
            else -> z
        }
        return dominant >= 0f
    }
}
