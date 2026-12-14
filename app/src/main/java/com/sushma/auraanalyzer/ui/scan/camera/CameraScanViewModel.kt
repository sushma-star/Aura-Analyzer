package com.sushma.auraanalyzer.ui.scan.camera

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sushma.auraanalyzer.AppContainer
import com.sushma.auraanalyzer.data.model.AuraReading
import com.sushma.auraanalyzer.data.model.MeasureKey
import com.sushma.auraanalyzer.data.model.Measurement
import com.sushma.auraanalyzer.data.model.ScanType
import com.sushma.auraanalyzer.domain.AuraEngine
import com.sushma.auraanalyzer.sensors.FaceFrame
import com.sushma.auraanalyzer.sensors.Halo
import com.sushma.auraanalyzer.sensors.RunningStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CameraPhase { LOOKING, SCANNING, LOST, CAPTURING, SAVING, DONE }

data class CameraUiState(
    val phase: CameraPhase = CameraPhase.LOOKING,
    val progress: Float = 0f,
    val faceFound: Boolean = false,
    val smile: Float = 0f,
    val eyesOpen: Float = 0f,
    val brightness: Float = 0f,
    val warmth: Float = 0f,
    val useFrontCamera: Boolean = true,
    val liveAura: AuraReading? = null,
    val resultId: String? = null,
)

/** Camera detection: the scan starts by itself once a face stays in view. */
class CameraScanViewModel(private val app: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(CameraUiState())
    val state: StateFlow<CameraUiState> = _state.asStateFlow()

    /** Latest glow mask around the person's outline (kept out of the main state to avoid heavy diffs). */
    private val _halo = MutableStateFlow<Halo?>(null)
    val halo: StateFlow<Halo?> = _halo.asStateFlow()

    private var consecutiveFaces = 0
    private var lastFrameAt = 0L
    private var scannedMs = 0L
    private var totalFrames = 0
    private var faceFrames = 0
    private val smile = RunningStats()
    private val eyes = RunningStats()
    private val yaw = RunningStats()
    private val brightness = RunningStats()
    private val warmth = RunningStats()

    /** Rolling window of recent frames for the live aura colours. */
    private val recent = ArrayDeque<FaceFrame>()
    private var framesSinceLive = 0

    fun flipCamera() = _state.update { it.copy(useFrontCamera = !it.useFrontCamera) }

    /** Called with every analysed camera frame. */
    fun onFrame(frame: FaceFrame) {
        frame.halo?.let { _halo.value = it }
        val now = SystemClock.elapsedRealtime()
        val delta = if (lastFrameAt == 0L) 0L else (now - lastFrameAt).coerceAtMost(250L)
        lastFrameAt = now

        updateLiveAura(frame)

        val phase = _state.value.phase
        if (phase == CameraPhase.CAPTURING || phase == CameraPhase.SAVING || phase == CameraPhase.DONE) return

        consecutiveFaces = if (frame.faceFound) consecutiveFaces + 1 else 0
        _state.update {
            it.copy(
                faceFound = frame.faceFound,
                smile = frame.smile ?: it.smile,
                eyesOpen = frame.eyesOpen ?: it.eyesOpen,
                brightness = frame.brightness,
                warmth = frame.warmth,
            )
        }

        val started = phase == CameraPhase.SCANNING || phase == CameraPhase.LOST
        if (!started) {
            if (consecutiveFaces >= START_AFTER_FRAMES) _state.update { it.copy(phase = CameraPhase.SCANNING) }
            return
        }

        totalFrames++
        brightness.add(frame.brightness)
        warmth.add(frame.warmth)
        if (frame.faceFound) {
            faceFrames++
            frame.smile?.let { smile.add(it) }
            frame.eyesOpen?.let { eyes.add(it) }
            yaw.add(frame.yaw)
            scannedMs += delta
        }
        _state.update {
            it.copy(
                phase = if (frame.faceFound) CameraPhase.SCANNING else CameraPhase.LOST,
                progress = scannedMs.toFloat() / SCAN_MS,
            )
        }
        // Scan done: ask the screen to capture the aura photo first.
        if (scannedMs >= SCAN_MS) _state.update { it.copy(phase = CameraPhase.CAPTURING, progress = 1f) }
    }

    /** The screen calls this after capturing (or failing to capture) the aura photo. */
    fun finishWithPhoto(photoPath: String?) {
        if (_state.value.phase != CameraPhase.CAPTURING) return
        _state.update { it.copy(phase = CameraPhase.SAVING) }
        val measurements = buildList {
            add(Measurement(MeasureKey.FACE_PRESENCE, faceFrames * 100f / totalFrames.coerceAtLeast(1)))
            if (smile.count > 0) add(Measurement(MeasureKey.SMILE, smile.average * 100f))
            if (eyes.count > 0) add(Measurement(MeasureKey.EYES_OPEN, eyes.average * 100f))
            add(Measurement(MeasureKey.HEAD_STILLNESS, stillnessFrom(yaw.stdDev)))
            add(Measurement(MeasureKey.SCENE_BRIGHTNESS, brightness.average * 100f))
            add(Measurement(MeasureKey.LIGHT_WARMTH, ((warmth.average + 1f) * 50f).coerceIn(0f, 100f)))
        }
        viewModelScope.launch {
            val id = app.recorder.finish(ScanType.CAMERA, scannedMs, measurements, photoPath)
            _state.update { it.copy(phase = CameraPhase.DONE, resultId = id) }
        }
    }

    /** Recomputes the live aura from the last ~2 seconds so the glow reacts to expression and movement. */
    private fun updateLiveAura(frame: FaceFrame) {
        recent.addLast(frame)
        if (recent.size > LIVE_WINDOW) recent.removeFirst()
        if (++framesSinceLive < LIVE_EVERY) return
        framesSinceLive = 0
        val faces = recent.filter { it.faceFound }
        if (faces.isEmpty()) return
        val yawStats = RunningStats().apply { faces.forEach { add(it.yaw) } }
        val measurements = buildList {
            add(Measurement(MeasureKey.FACE_PRESENCE, faces.size * 100f / recent.size))
            faces.mapNotNull { it.smile }.takeIf { it.isNotEmpty() }?.let { add(Measurement(MeasureKey.SMILE, it.average().toFloat() * 100f)) }
            faces.mapNotNull { it.eyesOpen }.takeIf { it.isNotEmpty() }?.let { add(Measurement(MeasureKey.EYES_OPEN, it.average().toFloat() * 100f)) }
            add(Measurement(MeasureKey.HEAD_STILLNESS, stillnessFrom(yawStats.stdDev)))
            add(Measurement(MeasureKey.SCENE_BRIGHTNESS, recent.map { it.brightness }.average().toFloat() * 100f))
            add(Measurement(MeasureKey.LIGHT_WARMTH, ((recent.map { it.warmth }.average().toFloat() + 1f) * 50f).coerceIn(0f, 100f)))
        }
        _state.update { it.copy(liveAura = AuraEngine.compute(measurements)) }
    }

    private fun stillnessFrom(yawStd: Float) = (100f - yawStd / MAX_YAW_STD * 100f).coerceIn(0f, 100f)

    private companion object {
        const val SCAN_MS = 7000L
        const val START_AFTER_FRAMES = 3
        const val MAX_YAW_STD = 12f
        const val LIVE_WINDOW = 20
        const val LIVE_EVERY = 4
    }
}
