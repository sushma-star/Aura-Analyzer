package com.sushma.auraanalyzer.sensors

import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.SegmentationMask
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions

/** What one camera frame tells us. Probabilities are 0..1, null when unknown. */
data class FaceFrame(
    val faceFound: Boolean,
    val smile: Float?,
    val eyesOpen: Float?,
    val yaw: Float,
    val brightness: Float,  // 0..1 average luma of the whole scene
    val warmth: Float,      // -1 (cool/blue light) .. +1 (warm/yellow light) of the whole scene
    val halo: Halo? = null, // soft glow around the person's outline (upright, not mirrored)
)

/**
 * CameraX analyzer: runs ML Kit face detection + selfie segmentation on-device and measures
 * the scene light (brightness + colour temperature) from the YUV planes.
 */
class FaceFrameAnalyzer(private val onFrame: (FaceFrame) -> Unit) : ImageAnalysis.Analyzer {

    private val detector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setMinFaceSize(0.2f)
            .build()
    )

    private val segmenter = Segmentation.getClient(
        SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.STREAM_MODE)
            .build()
    )

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(image: ImageProxy) {
        val media = image.image
        if (media == null) {
            image.close(); return
        }
        val (brightness, warmth) = sceneLight(image)
        val rotation = image.imageInfo.rotationDegrees
        val uprightWidth = if (rotation % 180 == 0) image.width else image.height
        val input = InputImage.fromMediaImage(media, rotation)
        val faceTask = detector.process(input)
        val maskTask = segmenter.process(input)
        Tasks.whenAllComplete(faceTask, maskTask)
            .addOnSuccessListener {
                val faces = if (faceTask.isSuccessful) faceTask.result else emptyList()
                val face = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                val eyes = listOfNotNull(face?.leftEyeOpenProbability, face?.rightEyeOpenProbability)
                val halo = if (maskTask.isSuccessful) haloOf(maskTask.result, rotation, uprightWidth) else null
                onFrame(
                    FaceFrame(
                        faceFound = face != null,
                        smile = face?.smilingProbability,
                        eyesOpen = eyes.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
                        yaw = face?.headEulerAngleY ?: 0f,
                        brightness = brightness,
                        warmth = warmth,
                        halo = halo,
                    )
                )
            }
            .addOnCompleteListener { image.close() }
    }

    /** Builds the halo; if the mask came back in sensor orientation, rotates it upright. */
    private fun haloOf(mask: SegmentationMask?, rotation: Int, uprightWidth: Int): Halo? = mask?.let {
        val buffer = it.buffer
        buffer.rewind()
        val halo = runCatching { HaloBuilder.build(buffer, it.width, it.height) }.getOrNull() ?: return null
        if (rotation % 180 != 0 && it.width != uprightWidth) halo.rotated(rotation) else halo
    }

    fun close() {
        detector.close()
        segmenter.close()
    }

    /** Samples the Y, U and V planes on a sparse grid. */
    private fun sceneLight(image: ImageProxy): Pair<Float, Float> {
        val planes = image.planes
        if (planes.size < 3) return 0.5f to 0f
        val y = planes[0]; val u = planes[1]; val v = planes[2]
        val w = image.width; val h = image.height
        var lumaSum = 0L; var uSum = 0L; var vSum = 0L; var n = 0
        val step = 16
        var row = 0
        while (row < h) {
            var col = 0
            while (col < w) {
                lumaSum += y.buffer.get(row * y.rowStride + col * y.pixelStride).toInt() and 0xFF
                val cIndexU = (row / 2) * u.rowStride + (col / 2) * u.pixelStride
                val cIndexV = (row / 2) * v.rowStride + (col / 2) * v.pixelStride
                if (cIndexU < u.buffer.limit() && cIndexV < v.buffer.limit()) {
                    uSum += u.buffer.get(cIndexU).toInt() and 0xFF
                    vSum += v.buffer.get(cIndexV).toInt() and 0xFF
                }
                n++
                col += step
            }
            row += step
        }
        if (n == 0) return 0.5f to 0f
        val brightness = lumaSum.toFloat() / n / 255f
        // Warm light pushes V (red) up and U (blue) down.
        val warmth = (((vSum - uSum).toFloat() / n) / 40f).coerceIn(-1f, 1f)
        return brightness to warmth
    }
}
