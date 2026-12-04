package com.velo.engine

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.accessibilityservice.GestureDescription.StrokeDescription
import android.graphics.Path
import android.os.Build
import android.view.accessibility.AccessibilityEvent

/**
 * Accessibility service that performs vertical swipes via [dispatchGesture].
 *
 * Important: it must NOT read screen content, so [eventTypes] is left as `typeNone` in the
 * service configuration and this service never requests `canRetrieveWindowContent`.
 */
class VeloAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile var instance: VeloAccessibilityService? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        VeloEngine.setAccessibilityEnabled(true)
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        VeloEngine.setAccessibilityEnabled(false)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally empty: we do not read screen content. We only track the active
        // package name via TYPE_WINDOW_STATE_CHANGED in the manifest-bound receiver below if
        // needed; here we simply ignore content events to honor the "no screen reading" rule.
    }

    override fun onInterrupt() {
        // No-op.
    }

    /**
     * Performs a single vertical swipe gesture to advance/rewind one short video.
     * [direction] NEXT scrolls from lower screen to upper screen (next video),
     * PREVIOUS scrolls from upper to lower (previous video).
     */
    fun performSingleVideoScroll(
        direction: ScrollDirection = ScrollDirection.NEXT,
        scrollDistanceRatio: Float = 0.72f,
        scrollDurationMs: Long = 300L
    ): Boolean {
        val (width, height) = getScreenDimensions()
        val travelDistance = height * scrollDistanceRatio.coerceIn(0.35f, 0.85f)
        val startX = width / 2f

        val (startY, endY) = if (direction == ScrollDirection.NEXT) {
            val sY = height * 0.80f
            val eY = (sY - travelDistance).coerceAtLeast(height * 0.08f)
            sY to eY
        } else {
            val sY = height * 0.20f
            val eY = (sY + travelDistance).coerceAtMost(height * 0.92f)
            sY to eY
        }

        val swipePath = Path().apply {
            moveTo(startX, startY)
            lineTo(startX, endY)
        }

        val gestureBuilder = GestureDescription.Builder()
        val stroke = StrokeDescription(
            swipePath,
            0L,
            scrollDurationMs.coerceIn(150L, 600L)
        )
        gestureBuilder.addStroke(stroke)

        dispatchGesture(gestureBuilder.build(), object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                super.onCompleted(gestureDescription)
            }
            override fun onCancelled(gestureDescription: GestureDescription?) {
                super.onCancelled(gestureDescription)
            }
        }, null)

        val dirText = if (direction == ScrollDirection.NEXT) "التالي" else "السابق"
        VeloEngine.addLogEntry(
            acceleration = VeloEngine.state.value.currentAcceleration,
            isExecuted = true,
            reason = "تم التمرير ($dirText)"
        )
        return true
    }

    private fun getScreenDimensions(): Pair<Int, Int> {
        val windowManager = getSystemService(android.content.Context.WINDOW_SERVICE) as android.view.WindowManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val metrics = android.util.DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getMetrics(metrics)
            metrics.widthPixels to metrics.heightPixels
        }
    }
}
