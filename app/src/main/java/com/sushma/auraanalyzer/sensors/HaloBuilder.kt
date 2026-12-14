package com.sushma.auraanalyzer.sensors

import android.graphics.Bitmap
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max
import kotlin.math.min

/**
 * Turns an ML Kit selfie-segmentation mask (one confidence value per pixel: 1 = person)
 * into a soft "halo" alpha bitmap that glows around the body outline.
 *
 * Work is done on a small grid (≈ 1/4 size) so it runs on every camera frame.
 */
/** Two alpha masks: a wide soft aura cloud and a tight glowing rim around the body. */
class Halo(val outer: Bitmap, val inner: Bitmap) {
    fun rotated(degrees: Int): Halo {
        val m = android.graphics.Matrix().apply { postRotate(degrees.toFloat()) }
        fun rot(b: Bitmap) = Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true)
        return Halo(rot(outer), rot(inner))
    }
}

object HaloBuilder {

    private const val DOWNSAMPLE = 4
    private const val INNER_RADIUS = 4
    private const val OUTER_RADIUS = 14

    /** @param mask float buffer of size [width] * [height]. */
    fun build(mask: ByteBuffer, width: Int, height: Int): Halo {
        val w = max(1, width / DOWNSAMPLE)
        val h = max(1, height / DOWNSAMPLE)
        val floats = mask.order(ByteOrder.nativeOrder()).asFloatBuffer()

        // 1. Downsample the person mask.
        val person = FloatArray(w * h)
        for (y in 0 until h) {
            val sy = min(height - 1, y * DOWNSAMPLE)
            for (x in 0 until w) {
                val sx = min(width - 1, x * DOWNSAMPLE)
                person[y * w + x] = floats.get(sy * width + sx)
            }
        }
        val body = boxBlur(person, w, h, 1) // softened edge

        // 2. Wide soft cloud + tight bright rim, both kept outside the body.
        val outer = boxBlur(boxBlur(person, w, h, OUTER_RADIUS), w, h, OUTER_RADIUS)
        val inner = boxBlur(boxBlur(person, w, h, INNER_RADIUS), w, h, INNER_RADIUS)
        return Halo(
            outer = toAlpha(w, h) { i -> (outer[i] * 2.2f).coerceAtMost(1f) * (1f - body[i] * 0.95f) },
            inner = toAlpha(w, h) { i -> (inner[i] * 1.6f).coerceAtMost(1f) * (1f - body[i] * 0.95f) },
        )
    }

    private inline fun toAlpha(w: Int, h: Int, value: (Int) -> Float): Bitmap {
        val alpha = ByteArray(w * h)
        for (i in alpha.indices) alpha[i] = (value(i) * 255f).toInt().coerceIn(0, 255).toByte()
        return Bitmap.createBitmap(w, h, Bitmap.Config.ALPHA_8).apply { copyPixelsFromBuffer(ByteBuffer.wrap(alpha)) }
    }

    /** Separable box blur (horizontal then vertical) with a running sum. */
    private fun boxBlur(src: FloatArray, w: Int, h: Int, r: Int): FloatArray {
        val tmp = FloatArray(src.size)
        val out = FloatArray(src.size)
        val size = (2 * r + 1).toFloat()
        for (y in 0 until h) {
            var sum = 0f
            for (x in -r..r) sum += src[y * w + x.coerceIn(0, w - 1)]
            for (x in 0 until w) {
                tmp[y * w + x] = sum / size
                sum += src[y * w + (x + r + 1).coerceIn(0, w - 1)] - src[y * w + (x - r).coerceIn(0, w - 1)]
            }
        }
        for (x in 0 until w) {
            var sum = 0f
            for (y in -r..r) sum += tmp[y.coerceIn(0, h - 1) * w + x]
            for (y in 0 until h) {
                out[y * w + x] = sum / size
                sum += tmp[(y + r + 1).coerceIn(0, h - 1) * w + x] - tmp[(y - r).coerceIn(0, h - 1) * w + x]
            }
        }
        return out
    }
}
