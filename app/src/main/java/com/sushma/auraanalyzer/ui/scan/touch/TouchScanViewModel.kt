package com.sushma.auraanalyzer.ui.scan.touch

import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sushma.auraanalyzer.AppContainer
import com.sushma.auraanalyzer.data.model.MeasureKey
import com.sushma.auraanalyzer.data.model.Measurement
import com.sushma.auraanalyzer.data.model.ScanType
import com.sushma.auraanalyzer.domain.AuraEngine
import com.sushma.auraanalyzer.sensors.RunningStats
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sqrt

enum class TouchPhase { IDLE, SCANNING, PAUSED, SAVING, DONE }

data class TouchUiState(
    val phase: TouchPhase = TouchPhase.IDLE,
    val progress: Float = 0f,
    val finger: Offset? = null,
    val pressure: Float = 0f,
    val steadiness: Float = 100f,
    val stillness: Float = 100f,
    val magneticField: Float? = null,
    val resultId: String? = null,
)

class TouchScanViewModel(private val app: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(TouchUiState())
    val state: StateFlow<TouchUiState> = _state.asStateFlow()

    private val scanMs = (AuraEngine.TOUCH_TARGET_SECONDS * 1000).toLong()
    private var elapsedMs = 0L
    private var ticker: Job? = null

    private val xStats = RunningStats()
    private val yStats = RunningStats()
    private val pressureStats = RunningStats()
    private val motionStats = RunningStats()
    private val magneticStats = RunningStats()

    private val scanning get() = _state.value.phase == TouchPhase.SCANNING

    init {
        viewModelScope.launch {
            app.sensors.magneticField().collect { field ->
                if (scanning) magneticStats.add(field)
                _state.update { it.copy(magneticField = field) }
            }
        }
        viewModelScope.launch {
            app.sensors.motion().collect { m ->
                if (scanning) {
                    motionStats.add(m)
                    _state.update { it.copy(stillness = stillnessFrom(motionStats.average)) }
                }
            }
        }
    }

    /** Positions are in dp so steadiness is the same on every screen density. */
    fun onFingerDown(position: Offset, pressure: Float) {
        val phase = _state.value.phase
        if (phase == TouchPhase.SAVING || phase == TouchPhase.DONE) return
        _state.update { it.copy(phase = TouchPhase.SCANNING, finger = position) }
        addSample(position, pressure)
        ticker?.cancel()
        ticker = viewModelScope.launch {
            while (isActive && scanning) {
                delay(TICK_MS)
                elapsedMs += TICK_MS
                _state.update { it.copy(progress = elapsedMs.toFloat() / scanMs) }
                if (elapsedMs >= scanMs) {
                    finish()
                    break
                }
            }
        }
    }

    fun onFingerMove(position: Offset, pressure: Float) {
        if (!scanning) return
        addSample(position, pressure)
        _state.update { it.copy(finger = position) }
    }

    fun onFingerUp() {
        if (!scanning) return
        ticker?.cancel()
        _state.update { it.copy(phase = TouchPhase.PAUSED, finger = null) }
    }

    private fun addSample(position: Offset, pressure: Float) {
        xStats.add(position.x)
        yStats.add(position.y)
        pressureStats.add(pressure)
        val jitter = sqrt(xStats.stdDev * xStats.stdDev + yStats.stdDev * yStats.stdDev)
        _state.update {
            it.copy(pressure = pressureStats.average, steadiness = steadinessFrom(jitter))
        }
    }

    private suspend fun finish() {
        _state.update { it.copy(phase = TouchPhase.SAVING, finger = null, progress = 1f) }
        val s = _state.value
        val measurements = buildList {
            add(Measurement(MeasureKey.CONTACT_TIME, elapsedMs / 1000f))
            add(Measurement(MeasureKey.TOUCH_PRESSURE, pressureStats.average))
            add(Measurement(MeasureKey.TOUCH_STEADINESS, s.steadiness))
            if (motionStats.count > 0) add(Measurement(MeasureKey.DEVICE_STILLNESS, stillnessFrom(motionStats.average)))
            if (magneticStats.count > 0) {
                add(Measurement(MeasureKey.MAGNETIC_FIELD, magneticStats.average))
                add(Measurement(MeasureKey.MAGNETIC_VARIATION, magneticStats.stdDev))
            }
        }
        val id = app.recorder.finish(ScanType.TOUCH, elapsedMs, measurements)
        _state.update { it.copy(phase = TouchPhase.DONE, resultId = id) }
    }

    private fun steadinessFrom(jitterDp: Float) = (100f - jitterDp / MAX_JITTER_DP * 100f).coerceIn(0f, 100f)
    private fun stillnessFrom(motion: Float) = (100f - motion / MAX_MOTION * 100f).coerceIn(0f, 100f)

    private companion object {
        const val TICK_MS = 50L
        const val MAX_JITTER_DP = 10f
        const val MAX_MOTION = 0.6f
    }
}
