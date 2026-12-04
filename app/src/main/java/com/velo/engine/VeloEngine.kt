package com.velo.engine

import android.content.Context
import android.media.AudioManager
import androidx.compose.runtime.Immutable
import com.velo.data.VeloSettings
import com.velo.data.VolumeKeyScope
import com.velo.engine.detection.CalibrationError
import com.velo.engine.detection.CalibrationOutcome
import com.velo.engine.detection.CalibrationResult
import com.velo.engine.detection.CalibrationSession
import com.velo.engine.detection.CalibrationCalculator
import com.velo.engine.detection.Gesture
import com.velo.engine.detection.ProfileSwitcher
import com.velo.engine.detection.ShakeConfig
import com.velo.engine.detection.ShakeEvent
import com.velo.engine.detection.ShakeProfile
import com.velo.engine.detection.TiltAction
import com.velo.engine.detection.withProfile
import com.velo.ui.home.HomeUiState
import com.velo.ui.sandbox.ShakeLog
import com.velo.tile.VeloTileService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Immutable
data class CalibrationUiState(
    val active: Boolean = false,
    val collected: Int = 0,
    val target: Int = CalibrationCalculator.SAMPLES,
    val result: CalibrationResult? = null,
    val error: CalibrationError? = null,
)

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
    val detectionPaused: Boolean = false,
    val calibration: CalibrationUiState = CalibrationUiState(),
)

/**
 * نقطة الربط الوحيدة: المستشعر ← الإيماءة ← الواجهة.
 * شغّله من Foreground Service (فالمستشعر يتوقف في الخلفية بدونها).
 */
object VeloEngine : ProfileSwitcher {
    private const val MAX_SAMPLES = 60      // ~3 ثوانٍ عند 20Hz
    private const val MAX_LOGS = 80
    private const val MIN_COOLDOWN_MS = 500L
    private const val FEEDBACK_SUPPRESS_MS = 220L

    private val _state = MutableStateFlow(EngineState())
    val state: StateFlow<EngineState> = _state.asStateFlow()

    @Volatile
    var settings: VeloSettings = VeloSettings()
        private set

    /** لمراقبة الإعدادات حيّاً (الكبسولة مثلاً) دون إعادة تشغيل الخدمة. */
    private val _settingsFlow = MutableStateFlow(VeloSettings())
    val settingsFlow: StateFlow<VeloSettings> = _settingsFlow.asStateFlow()

    /** يُستدعى عند تبديل الملف من المحرك ليتزامن مع الواجهة والحفظ. */
    @Volatile
    var profileSwitchSink: ((VeloSettings) -> Unit)? = null

    override val currentProfile: ShakeProfile get() = settings.profile

    /** هل الخدمة الأمامية/المستشعر قيد التشغيل حالياً. */
    val isRunning: Boolean get() = running

    override fun switchTo(profile: ShakeProfile) {
        val updated = settings.withProfile(profile)
        settings = updated
        _settingsFlow.value = updated
        profileSwitchSink?.invoke(updated)
    }

    /** يجب استدعاؤها من الواجهة/الخدمة بعد أي تغيير في الإعدادات. */
    fun updateSettings(s: VeloSettings) {
        settings = s
        _settingsFlow.value = s
        if (detector != null) syncOptionalSensors()
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val clock = SimpleDateFormat("HH:mm:ss", Locale.US)
    private var detector: ShakeDetector? = null
    private var tiltDetector: TiltDetector? = null
    private var proximityGate: ProximityGate? = null
    private var appContext: Context? = null
    private var cooldownJob: Job? = null
    private var paused = false
    private var nearPocket = false
    private var running = false
    private var calibrationSession: CalibrationSession? = null
    private var feedback: FeedbackController? = null

    fun start(context: Context) {
        if (detector != null) return
        appContext = context.applicationContext
        feedback = FeedbackController(context.applicationContext)
        detector = ShakeDetector(
            context.applicationContext,
            config = ::shakeConfig,
            onSample = ::pushSample,
            onEvents = ::onShakeEvents,
        ).also { d -> _state.update { s -> s.copy(sensorRunning = d.start()) } }
        running = true
        VeloDebug.d("engine start; accessibility instance=" + (VeloAccessibilityService.instance != null))
        syncOptionalSensors()
        VeloTileService.requestUpdate(context.applicationContext)
    }

    fun stop() {
        VeloDebug.d("engine stop")
        detector?.stop(); detector = null
        tiltDetector?.stop(); tiltDetector = null
        proximityGate?.stop(); proximityGate = null
        cooldownJob?.cancel()
        paused = false
        nearPocket = false
        running = false
        feedback = null
        calibrationSession = null
        _state.update {
            it.copy(
                sensorRunning = false, cooldownProgress = 0f,
                detectionPaused = false, calibration = CalibrationUiState(),
            )
        }
        appContext?.let { VeloTileService.requestUpdate(it) }
    }

    fun setOverlay(on: Boolean) = _state.update { it.copy(overlayOn = on) }
    fun clearLogs() = _state.update { it.copy(logs = emptyList()) }
    fun onAccessibilityChanged(on: Boolean) {
        VeloDebug.d(
            "accessibilityChanged=$on instance=" + (VeloAccessibilityService.instance != null) +
                " listed=" + (appContext?.let { VeloAccessibilityService.isEnabled(it) } ?: false),
        )
        _state.update { it.copy(accessibilityOn = on) }
        appContext?.let { VeloTileService.requestUpdate(it) }
    }

    /** من الكبسولة: لا تخضع لفترة التهدئة. */
    fun requestNext() = performSwipe(next = true, fromShake = false)
    fun requestPrevious() = performSwipe(next = false, fromShake = false)

    /** من خدمة الوصول عند ضغط زر صوت. يعيد true إن استُهلك الزر. */
    fun handleVolumeKey(keyCode: Int, action: Int, repeatCount: Int): Boolean {
        val ctx = appContext ?: return false
        val audio = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val inCall = audio != null && audio.mode != AudioManager.MODE_NORMAL
        val scopeActive = running && when (settings.volumeKeyScope) {
            VolumeKeyScope.SERVICE -> true
            VolumeKeyScope.CAPSULE -> _state.value.overlayOn
        }
        val decision = VolumeKeyRouter.decide(
            keyCode = keyCode,
            action = action,
            repeatCount = repeatCount,
            enabled = settings.volumeKeysEnabled,
            scopeActive = scopeActive,
            inCall = inCall,
        )
        decision.gesture?.let { performSwipe(next = it == Gesture.NEXT, fromShake = false) }
        return decision.consume
    }

    // ---- المعايرة ----

    fun startCalibration() {
        if (detector == null) return
        calibrationSession = CalibrationSession(requireJerk = settings.jerkFilterEnabled)
        _state.update {
            it.copy(calibration = CalibrationUiState(active = true, collected = 0, target = CalibrationCalculator.SAMPLES))
        }
    }

    fun cancelCalibration() {
        calibrationSession = null
        _state.update { it.copy(calibration = CalibrationUiState()) }
    }

    private fun trackCalibration(g: Float, jerk: Float) {
        val session = calibrationSession ?: return
        val outcome = session.add(g, jerk)
        if (outcome == null) {
            _state.update {
                it.copy(calibration = CalibrationUiState(active = true, collected = session.collected))
            }
            return
        }
        calibrationSession = null
        _state.update { s ->
            s.copy(
                calibration = when (outcome) {
                    is CalibrationOutcome.Success -> CalibrationUiState(result = outcome.result)
                    is CalibrationOutcome.Failure -> CalibrationUiState(error = outcome.error)
                }
            )
        }
    }

    // ---- الأحداث ----

    private fun onShakeEvents(events: List<ShakeEvent>) {
        var pulse = false
        var accepted = true
        for (e in events) {
            when (e) {
                is ShakeEvent.Peak -> trackCalibration(e.g, e.jerk)
                is ShakeEvent.Committed -> {
                    if (calibrationSession != null) continue
                    pulse = true; accepted = true
                    VeloDebug.d("shake accepted g=" + e.g + " gesture=" + e.gesture + " double=" + e.double)
                    log(e.g, true, if (e.double) "double" else null)
                    val ok = performSwipe(next = e.gesture == Gesture.NEXT, fromShake = true)
                    if (ok) confirmFeedback()
                    runCooldownRing()
                }
                is ShakeEvent.Rejected -> if (calibrationSession == null) {
                    pulse = true; accepted = false
                    log(e.g, false, "cooldown")
                }
            }
        }
        if (pulse) {
            _state.update { it.copy(pulseKey = it.pulseKey + 1, lastAccepted = accepted) }
        }
    }

    private fun performSwipe(next: Boolean, fromShake: Boolean): Boolean {
        val svc = VeloAccessibilityService.instance
        VeloDebug.d(
            "performSwipe next=" + next + " fromShake=" + fromShake +
                " instance=" + (svc != null) +
                " listed=" + (appContext?.let { VeloAccessibilityService.isEnabled(it) } ?: false),
        )
        if (svc == null) {
            VeloDebug.d("performSwipe aborted: accessibility instance is null")
            if (fromShake) log(0f, false, "no accessibility")
            return false
        }
        val ok = svc.swipe(next, settings)
        VeloDebug.d("performSwipe dispatched=" + ok)
        if (ok) _state.update { it.copy(swipeCount = it.swipeCount + 1) }
        return ok
    }

    /** تغذية راجعة فقط عند إيماءة نُفّذت فعلاً، مع تجاهل قصير يمنع احتساب الاهتزاز هزة. */
    private fun confirmFeedback() {
        val s = settings
        feedback?.onGestureConfirmed(s.hapticStrength, s.hapticEnabled, s.soundEnabled)
        if (s.hapticEnabled) detector?.suppressFor(FEEDBACK_SUPPRESS_MS)
    }

    private fun pushSample(g: Float) =
        _state.update { it.copy(samples = (it.samples + g).takeLast(MAX_SAMPLES)) }

    private fun stamp(): String = synchronized(clock) { clock.format(Date()) }

    private fun log(g: Float, ok: Boolean, reason: String?) = _state.update {
        val entry = ShakeLog(stamp(), g, ok, reason)
        it.copy(logs = (listOf(entry) + it.logs).take(MAX_LOGS))
    }

    private fun runCooldownRing() {
        cooldownJob?.cancel()
        cooldownJob = scope.launch {
            val total = settings.cooldownMs.coerceAtLeast(MIN_COOLDOWN_MS.toFloat())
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

    // ---- الإعدادات/الملفات ----

    private fun shakeConfig() = with(settings) {
        ShakeConfig(
            sensitivityG = sensitivityG,
            jerkThresholdGps = jerkThresholdGps,
            cooldownMs = cooldownMs.toLong().coerceAtLeast(MIN_COOLDOWN_MS),
            jerkFilterEnabled = jerkFilterEnabled,
            directionEnabled = directionEnabled,
            invertDirection = invertDirection,
            doubleShakeEnabled = doubleShakeEnabled,
            doubleShakeWindowMs = doubleShakeWindowMs.toLong().coerceIn(250, 900),
        )
    }

    private fun syncOptionalSensors() {
        val ctx = appContext ?: return

        if (settings.pocketModeEnabled) {
            if (proximityGate == null) {
                proximityGate = ProximityGate(ctx) { near ->
                    nearPocket = near
                    refreshPause()
                }
            }
            proximityGate?.start()
        } else {
            proximityGate?.stop()
            proximityGate = null
            nearPocket = false
            refreshPause()
        }

        if (settings.tiltEnabled) {
            if (tiltDetector == null) tiltDetector = TiltDetector(ctx) { side -> onTilt(side) }
            if (tiltDetector?.start() != true) {
                tiltDetector = null // مستشعر الجاذبية غير متوفر
            }
        } else {
            tiltDetector?.stop()
            tiltDetector = null
        }
    }

    private fun refreshPause() = detector?.setPaused(paused || nearPocket)

    // ---- الميل ----

    private fun onTilt(side: Int) {
        val action = if (side > 0) settings.tiltRightAction else settings.tiltLeftAction
        when (action) {
            TiltAction.OFF -> Unit
            TiltAction.MUTE -> toggleMute()
            TiltAction.TOGGLE_DETECTION -> toggleDetection()
        }
    }

    private fun toggleMute() {
        val ctx = appContext ?: return
        try {
            val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val muted = am.isStreamMute(AudioManager.STREAM_MUSIC)
            val adjustment = if (muted) AudioManager.ADJUST_UNMUTE else AudioManager.ADJUST_MUTE
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, adjustment, 0)
            log(0f, false, if (muted) "unmuted" else "muted")
        } catch (_: SecurityException) {
            // وضع عدم الإزعاج أو سياسة الجهاز تمنع تغيير الصوت
            log(0f, false, "mute blocked")
        }
    }

    private fun toggleDetection() {
        paused = !paused
        refreshPause()
        _state.update { it.copy(detectionPaused = paused) }
        log(0f, false, if (paused) "detection off" else "detection on")
    }

    /** مؤقت: نسخ سجلات التشخيص إلى قائمة ساحة الاختبار. */
    private fun appendDebug(msg: String) = _state.update {
        it.copy(logs = (listOf(ShakeLog(stamp(), 0f, false, msg)) + it.logs).take(MAX_LOGS))
    }

    init { VeloDebug.sink = ::appendDebug }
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
