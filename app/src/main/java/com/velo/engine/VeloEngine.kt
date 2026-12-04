package com.velo.engine

import android.content.Context
import androidx.compose.runtime.Immutable
import com.velo.ui.home.HomeUiState
import com.velo.ui.sandbox.ShakeLog
import com.velo.ui.settings.VeloSettings
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class EngineState(
    val sensorRunning: Boolean = false,
    val accessibilityOn: Boolean = false,
    val overlayOn: Boolean = false,
    val swipeCount: Int = 0,
    val samples: List<Float> = emptyList(),
    val logs: List<ShakeLog> = emptyList(),
    val pulseKey: Int = 0,
    val lastAccepted: Boolean = true,
    val cooldownProgress: Float = 0f,
)

/**
 * نقطة الربط الوحيدة: المستشعر ← الإيماءة ← الواجهة.
 * شغّله من Foreground Service (فالمستشعر يتوقف في الخلفية بدونها).
 */
object VeloEngine {
    private const val MAX_SAMPLES = 60      // ~3 ثوانٍ عند 20Hz
    private const val MAX_LOGS = 80

    private val _state = MutableStateFlow(EngineState())
    val state: StateFlow<EngineState> = _state.asStateFlow()

    /** حدّثها من DataStore/SettingsScreen. */
    @Volatile var settings = VeloSettings()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val clock = SimpleDateFormat("HH:mm:ss", Locale.US)
    private var detector: ShakeDetector? = null
    private var cooldownJob: Job? = null

    fun start(context: Context) {
        if (detector != null) return
        detector = ShakeDetector(
            context.applicationContext,
            thresholdG = { settings.sensitivityG },
            cooldownMs = { settings.cooldownMs.toLong() },
            onSample = ::pushSample,
            onShake = ::onShake,
        ).also { _state.update { s -> s.copy(sensorRunning = it.start()) } }
    }

    fun stop() {
        detector?.stop(); detector = null; cooldownJob?.cancel()
        _state.update { it.copy(sensorRunning = false, cooldownProgress = 0f) }
    }

    fun setOverlay(on: Boolean) = _state.update { it.copy(overlayOn = on) }
    fun clearLogs() = _state.update { it.copy(logs = emptyList()) }
    fun onAccessibilityChanged(on: Boolean) = _state.update { it.copy(accessibilityOn = on) }

    /** من الكبسولة: لا تخضع لفترة التهدئة. */
    fun requestNext() = performSwipe(next = true, fromShake = false)
    fun requestPrevious() = performSwipe(next = false, fromShake = false)

    private fun onShake(r: ShakeResult) {
        when (r) {
            is ShakeResult.Accepted -> {
                log(r.g, true, null)
                performSwipe(next = true, fromShake = true)   // الهز = التالي فقط
                runCooldownRing()
            }
            is ShakeResult.Rejected -> log(r.g, false, r.reason)
        }
        _state.update { it.copy(pulseKey = it.pulseKey + 1, lastAccepted = r is ShakeResult.Accepted) }
    }

    private fun performSwipe(next: Boolean, fromShake: Boolean) {
        val svc = VeloAccessibilityService.instance
        if (svc == null) { if (fromShake) log(0f, false, "no accessibility"); return }
        if (svc.swipe(next, settings)) _state.update { it.copy(swipeCount = it.swipeCount + 1) }
    }

    private fun pushSample(g: Float) =
        _state.update { it.copy(samples = (it.samples + g).takeLast(MAX_SAMPLES)) }

    private fun log(g: Float, ok: Boolean, reason: String?) = _state.update {
        val entry = ShakeLog(clock.format(Date()), g, ok, reason)
        it.copy(logs = (listOf(entry) + it.logs).take(MAX_LOGS))
    }

    private fun runCooldownRing() {
        cooldownJob?.cancel()
        cooldownJob = scope.launch {
            val total = settings.cooldownMs.coerceAtLeast(ShakeDetector.MIN_COOLDOWN_MS.toFloat())
            val t0 = System.nanoTime()
            while (isActive) {
                val p = ((System.nanoTime() - t0) / 1_000_000f / total).coerceIn(0f, 1f)
                _state.update { it.copy(cooldownProgress = p) }
                if (p >= 1f) break
                delay(16)
            }
            _state.update { it.copy(cooldownProgress = 0f) }
        }
    }
}

/** تحويل جاهز للشاشة الرئيسية. */
fun EngineState.toHomeState(settings: VeloSettings) = HomeUiState(
    serviceRunning = sensorRunning,
    accessibilityEnabled = accessibilityOn,
    overlayEnabled = overlayOn,
    swipeCount = swipeCount,
    samples = samples,
    threshold = settings.sensitivityG,
)
