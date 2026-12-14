package com.sushma.auraanalyzer.ui.scan.camera

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import com.sushma.auraanalyzer.sensors.Halo
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.sushma.auraanalyzer.R
import com.sushma.auraanalyzer.data.model.AuraVerdict
import com.sushma.auraanalyzer.ui.theme.AuraColors
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

/** How strongly the aura glows for each verdict. */
fun AuraVerdict.glowStrength(): Float = when (this) {
    AuraVerdict.GOOD -> 1f
    AuraVerdict.BALANCED -> 0.78f
    AuraVerdict.BAD -> 0.55f
}

/** Where the (centre-cropped) halo lands on a view of the given size — same math as PreviewView FILL_CENTER. */
private fun haloRect(viewW: Float, viewH: Float, bmpW: Int, bmpH: Int): RectF {
    val scale = max(viewW / bmpW, viewH / bmpH)
    val w = bmpW * scale
    val h = bmpH * scale
    val left = (viewW - w) / 2f
    val top = (viewH - h) / 2f
    return RectF(left, top, left + w, top + h)
}

/** Live animated aura drawn over the camera preview. */
@Composable
fun AuraGlowOverlay(
    outer: ImageBitmap?,
    inner: ImageBitmap?,
    mirror: Boolean,
    primary: Color,
    secondary: Color,
    verdict: AuraVerdict,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "glow")
    val phase by transition.animateFloat(
        0f, (2 * PI).toFloat(), infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "phase"
    )
    val strength = verdict.glowStrength()
    Canvas(modifier) {
        if (outer == null || inner == null) return@Canvas
        val rect = haloRect(size.width, size.height, outer.width, outer.height)
        // Bad aura flickers like a storm; good aura breathes smoothly.
        val flicker = if (verdict == AuraVerdict.BAD) 0.72f + 0.28f * sin(phase * 7f) * sin(phase * 3f) else 1f
        val breath = 0.82f + 0.18f * sin(phase)
        val wave = 0.5f + 0.5f * sin(phase * 2f + 1f)
        withTransform({ if (mirror) scale(-1f, 1f, center) }) {
            drawHaloLayer(outer, rect, secondary, 0.85f * strength * breath * flicker)
            drawHaloLayer(outer, rect, lerp(secondary, primary, 0.5f), 0.35f * strength * wave * flicker)
            drawHaloLayer(inner, rect, primary, 0.95f * strength * flicker)
        }
    }
}

private fun DrawScope.drawHaloLayer(bmp: ImageBitmap, rect: RectF, color: Color, alpha: Float) {
    drawImage(
        image = bmp,
        dstOffset = IntOffset(rect.left.toInt(), rect.top.toInt()),
        dstSize = IntSize(rect.width().toInt(), rect.height().toInt()),
        alpha = alpha.coerceIn(0f, 1f),
        colorFilter = ColorFilter.tint(color),
        blendMode = BlendMode.Screen,
        filterQuality = FilterQuality.High,
    )
}

/** Builds and saves "aura photos": camera frame + glow + a caption band. */
object AuraPhoto {

    fun composite(
        context: Context,
        frame: Bitmap,
        halo: Halo?,
        mirror: Boolean,
        primary: Color,
        secondary: Color,
        verdict: AuraVerdict,
        positiveEnergy: Int,
    ): Bitmap {
        val out = frame.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val w = out.width.toFloat()
        val h = out.height.toFloat()
        val strength = verdict.glowStrength()

        if (halo != null) {
            val rect = haloRect(w, h, halo.outer.width, halo.outer.height)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
            }
            canvas.save()
            if (mirror) canvas.scale(-1f, 1f, w / 2f, h / 2f)
            val layers = listOf(
                Triple(halo.outer, secondary, 0.85f),
                Triple(halo.outer, lerp(secondary, primary, 0.5f), 0.3f),
                Triple(halo.inner, primary, 0.95f),
            )
            for ((bmp, color, a) in layers) {
                paint.color = color.toArgb()
                paint.alpha = (255 * a * strength).toInt().coerceIn(0, 255)
                canvas.drawBitmap(bmp, null, rect, paint)
            }
            canvas.restore()
        }

        // Caption band: "Aura Analyzer · Good aura · 78% positive"
        val band = h * 0.11f
        val bandPaint = Paint().apply {
            shader = LinearGradient(0f, h - band * 1.6f, 0f, h, AuraColors.Transparent.toArgb(), AuraColors.Night.toArgb(), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, h - band * 1.6f, w, h, bandPaint)
        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AuraColors.TextPrimary.toArgb()
            textSize = band * 0.34f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AuraColors.TextSecondary.toArgb()
            textSize = band * 0.22f
        }
        val verdictText = context.getString(
            when (verdict) {
                AuraVerdict.GOOD -> R.string.verdict_good
                AuraVerdict.BALANCED -> R.string.verdict_balanced
                AuraVerdict.BAD -> R.string.verdict_bad
            }
        )
        val pad = w * 0.05f
        canvas.drawText(verdictText, pad, h - band * 0.55f, title)
        canvas.drawText(
            context.getString(R.string.photo_caption, context.getString(R.string.app_name), positiveEnergy),
            pad, h - band * 0.2f, sub,
        )
        // Colour dots
        val dot = Paint(Paint.ANTI_ALIAS_FLAG)
        val r = band * 0.12f
        dot.color = primary.toArgb(); canvas.drawCircle(w - pad - r * 3.2f, h - band * 0.45f, r, dot)
        dot.color = secondary.toArgb(); canvas.drawCircle(w - pad - r, h - band * 0.45f, r, dot)
        return out
    }

    /** Private copy kept with the person's history entry. */
    fun saveForHistory(context: Context, bitmap: Bitmap): String? = runCatching {
        val dir = File(context.filesDir, "aura_photos").apply { mkdirs() }
        val file = File(dir, "${UUID.randomUUID()}.jpg")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        file.absolutePath
    }.getOrNull()

    /** Public copy in the phone gallery (Pictures/AuraAnalyzer). */
    fun saveToGallery(context: Context, bitmap: Bitmap): Boolean = runCatching {
        val name = "aura_${System.currentTimeMillis()}.jpg"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/AuraAnalyzer")
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            context.contentResolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) } ?: return false
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: return false
            FileOutputStream(File(dir, name)).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        }
        true
    }.getOrDefault(false)
}
