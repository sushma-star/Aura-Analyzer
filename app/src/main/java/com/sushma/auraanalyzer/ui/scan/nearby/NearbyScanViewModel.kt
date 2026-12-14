package com.sushma.auraanalyzer.ui.scan.nearby

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sushma.auraanalyzer.AppContainer
import com.sushma.auraanalyzer.data.model.MeasureKey
import com.sushma.auraanalyzer.data.model.Measurement
import com.sushma.auraanalyzer.data.model.ScanType
import com.sushma.auraanalyzer.sensors.RunningStats
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class NearbyPhase { ARMED, SCANNING, SAVING, DONE }

data class NearbyUiState(
    val phase: NearbyPhase = NearbyPhase.ARMED,
    val progress: Float = 0f,
    val hasProximity: Boolean = true,
    val near: Boolean = false,
    val distanceCm: Float? = null,
    val lux: Float? = null,
    val magneticField: Float? = null,
    val resultId: String? = null,
)

/** Nearby detection: the proximity sensor arms the scan, which starts when someone comes close. */
class NearbyScanViewModel(private val app: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(NearbyUiState(hasProximity = app.sensors.hasProximity))
    val state: StateFlow<NearbyUiState> = _state.asStateFlow()

    private val range = app.sensors.proximityRange
    private val baselineLight = RunningStats()
    private val scanLight = RunningStats()
    private val magnetic = RunningStats()
    private val motion = RunningStats()
    private var nearTicks = 0
    private var totalTicks = 0
    private var timer: Job? = null

    private val scanning get() = _state.value.phase == NearbyPhase.SCANNING

    init {
        viewModelScope.launch {
            app.sensors.proximity().collect { cm ->
                val near = cm < range
                _state.update { it.copy(near = near, distanceCm = cm) }
                if (near && _state.value.phase == NearbyPhase.ARMED) startScan()
            }
        }
        viewModelScope.launch {
            app.sensors.light().collect { lux ->
                when (_state.value.phase) {
                    NearbyPhase.ARMED -> baselineLight.add(lux)
                    NearbyPhase.SCANNING -> scanLight.add(lux)
                    else -> Unit
                }
                _state.update { it.copy(lux = lux) }
            }
        }
        viewModelScope.launch {
            app.sensors.magneticField().collect { field ->
                if (scanning) magnetic.add(field)
                _state.update { it.copy(magneticField = field) }
            }
        }
        viewModelScope.launch {
            app.sensors.motion().collect { if (scanning) motion.add(it) }
        }
    }

    fun startScan() {
        if (_state.value.phase != NearbyPhase.ARMED) return
        _state.update { it.copy(phase = NearbyPhase.SCANNING, progress = 0f) }
        timer?.cancel()
        timer = viewModelScope.launch {
            var elapsed = 0L
            while (elapsed < SCAN_MS) {
                delay(TICK_MS)
                elapsed += TICK_MS
                totalTicks++
                if (_state.value.near) nearTicks++
                _state.update { it.copy(progress = elapsed.toFloat() / SCAN_MS) }
            }
            finish(elapsed)
        }
    }

    private suspend fun finish(elapsed: Long) {
        _state.update { it.copy(phase = NearbyPhase.SAVING, progress = 1f) }
        val measurements = buildList {
            if (_state.value.hasProximity) add(Measurement(MeasureKey.PROXIMITY_NEAR, nearTicks * 100f / totalTicks.coerceAtLeast(1)))
            if (scanLight.count > 0) {
                add(Measurement(MeasureKey.AMBIENT_LIGHT, scanLight.average))
                if (baselineLight.count > 0 && baselineLight.average > 1f) {
                    val drop = (baselineLight.average - scanLight.average) / baselineLight.average * 100f
                    add(Measurement(MeasureKey.LIGHT_CHANGE, drop.coerceIn(0f, 100f)))
                }
            }
            if (magnetic.count > 0) {
                add(Measurement(MeasureKey.MAGNETIC_FIELD, magnetic.average))
                add(Measurement(MeasureKey.MAGNETIC_VARIATION, magnetic.stdDev))
            }
            if (motion.count > 0) add(Measurement(MeasureKey.DEVICE_STILLNESS, (100f - motion.average / 0.6f * 100f).coerceIn(0f, 100f)))
        }
        val id = app.recorder.finish(ScanType.NEARBY, elapsed, measurements)
        _state.update { it.copy(phase = NearbyPhase.DONE, resultId = id) }
    }

    private companion object {
        const val SCAN_MS = 6000L
        const val TICK_MS = 100L
    }
}
