package com.velo.engine

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorJob

/** Snapshot of engine state observed by the UI. */
data class EngineState(
    val isServiceRunning: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val currentAcceleration: Float = 0f,
    val scrollCount: Int = 0,
    val currentSettings: ShakeSettings = ShakeSettings(),
    val activePackageName: String = "",
    val isPhoneCallActive: Boolean = false,
    val isScreenOn: Boolean = true,
    val logEntries: List<LogEntry> = emptyList()
)

/**
 * Singleton glue between the shake sensor, the accessibility gesture layer and the UI.
 *
 * Exposes [state] (a [StateFlow<EngineState>]) and keeps [ShakeSettings] in sync with
 * DataStore. The daily scroll counter is persisted per calendar day and resets at local
 * midnight.
 */
object VeloEngine {

    private val serviceScope = CoroutineScope(supervisorJob + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(EngineState())
    val state: StateFlow<EngineState> = _state.asStateFlow()

    private val _shakeEvents = MutableSharedFlow<Unit>(replay = 0, extraBufferCapacity = 1)
    val shakeEvents: SharedFlow<Unit> = _shakeEvents.asSharedFlow()

    private lateinit var repository: SettingsRepository
    private var todayEpochDay: Long = System.currentTimeMillis() / 86_400_000

    /** Initialize once with a Context (called from MainActivity before first composition). */
    fun initialize(context: Context) {
        repository = SettingsRepository(context.applicationContext)
        todayEpochDay = System.currentTimeMillis() / 86_400_000
        serviceScope.launch {
            val saved = repository.settingsFlow.first()
            _state.update { it.copy(currentSettings = saved) }
            loadTodayScrollCount()
        }
    }

    private fun loadTodayScrollCount() {
        serviceScope.launch {
            val saved = repository.loadScrollCountFor(todayEpochDay)
            _state.update { it.copy(scrollCount = saved) }
        }
    }

    fun setServiceRunning(running: Boolean) {
        _state.update { it.copy(isServiceRunning = running) }
    }

    fun setAccessibilityEnabled(enabled: Boolean) {
        _state.update { it.copy(isAccessibilityEnabled = enabled) }
    }

    fun updateAcceleration(accel: Float) {
        _state.update { it.copy(currentAcceleration = accel) }
    }

    fun incrementScrollCount() {
        serviceScope.launch {
            val now = System.currentTimeMillis()
            val day = now / 86_400_000
            if (day != todayEpochDay) {
                todayEpochDay = day
                repository.saveScrollCount(day, 1)
                _state.update { it.copy(scrollCount = 1) }
                return@launch
            }
            val next = _state.value.scrollCount + 1
            repository.saveScrollCount(day, next)
            _state.update { it.copy(scrollCount = next) }
        }
    }

    fun resetScrollCount() {
        serviceScope.launch {
            repository.saveScrollCount(todayEpochDay, 0)
            _state.update { it.copy(scrollCount = 0) }
        }
    }

    fun updateSettings(settings: ShakeSettings) {
        _state.update { it.copy(currentSettings = settings) }
        serviceScope.launch { repository.updateSettings(settings) }
    }

    fun setActivePackageName(packageName: String) {
        _state.update { it.copy(activePackageName = packageName) }
    }

    fun setPhoneCallActive(active: Boolean) {
        _state.update { it.copy(isPhoneCallActive = active) }
    }

    fun setScreenOn(on: Boolean) {
        _state.update { it.copy(isScreenOn = on) }
    }

    fun addLogEntry(acceleration: Float, isExecuted: Boolean, reason: String,
                    packageName: String = _state.value.activePackageName) {
        val entry = LogEntry(acceleration = acceleration, isExecuted = isExecuted,
            reason = reason, packageName = packageName)
        _state.update { it.copy(logEntries = (entry + it.logEntries).take(50)) }
    }

    fun clearLogEntries() {
        _state.update { it.copy(logEntries = emptyList()) }
    }

    fun emitShakeEvent() {
        _shakeEvents.tryEmit(Unit)
    }

    val currentSettings: StateFlow<ShakeSettings>
        get() = state.map { it.currentSettings }.distinctUntilChanged()
    val scrollCount: StateFlow<Int>
        get() = state.map { it.scrollCount }.distinctUntilChanged()
    val currentAcceleration: StateFlow<Float>
        get() = state.map { it.currentAcceleration }.distinctUntilChanged()
    val logEntries: StateFlow<List<LogEntry>>
        get() = state.map { it.logEntries }.distinctUntilChanged()
    val isServiceRunning: StateFlow<Boolean>
        get() = state.map { it.isServiceRunning }.distinctUntilChanged()
    val isAccessibilityEnabled: StateFlow<Boolean>
        get() = state.map { it.isAccessibilityEnabled }.distinctUntilChanged()
}

