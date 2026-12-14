package com.sushma.auraanalyzer.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sushma.auraanalyzer.R
import com.sushma.auraanalyzer.ui.theme.AuraColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Deep-space gradient with drifting nebula glow and twinkling stars. */
@Composable
fun CosmicBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val stars = remember {
        val rnd = Random(7)
        List(70) { Triple(rnd.nextFloat(), rnd.nextFloat(), rnd.nextFloat()) }
    }
    val transition = rememberInfiniteTransition(label = "cosmic")
    val drift by transition.animateFloat(
        0f, 1f, infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse), label = "drift"
    )
    val twinkle by transition.animateFloat(
        0f, (2 * PI).toFloat(), infiniteRepeatable(tween(5000, easing = LinearEasing)), label = "twinkle"
    )
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AuraColors.Night, AuraColors.NightMid, AuraColors.Night)))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                Brush.radialGradient(
                    listOf(AuraColors.NightGlow.copy(alpha = 0.55f), AuraColors.Transparent),
                    center = Offset(size.width * (0.2f + 0.3f * drift), size.height * 0.18f),
                    radius = size.width * 0.8f,
                ),
                radius = size.width * 0.8f,
                center = Offset(size.width * (0.2f + 0.3f * drift), size.height * 0.18f),
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(AuraColors.Rose.copy(alpha = 0.12f), AuraColors.Transparent),
                    center = Offset(size.width * (0.9f - 0.3f * drift), size.height * 0.75f),
                    radius = size.width * 0.7f,
                ),
                radius = size.width * 0.7f,
                center = Offset(size.width * (0.9f - 0.3f * drift), size.height * 0.75f),
            )
            stars.forEach { (x, y, phase) ->
                val alpha = 0.25f + 0.55f * ((sin(twinkle + phase * 10f) + 1f) / 2f)
                drawCircle(AuraColors.Star.copy(alpha = alpha), radius = 0.8f + phase * 1.6f, center = Offset(x * size.width, y * size.height))
            }
        }
        content()
    }
}

/** Living, breathing aura orb drawn from two colours. */
@Composable
fun AuraOrb(
    primary: Color,
    secondary: Color,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp,
    intensity: Float = 0.8f,
    speedMs: Int = 9000,
) {
    val transition = rememberInfiniteTransition(label = "orb")
    val spin by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(speedMs, easing = LinearEasing)), label = "spin")
    val breath by transition.animateFloat(
        0.92f, 1.06f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breath"
    )
    val animatedIntensity by animateFloatAsState(intensity.coerceIn(0.15f, 1f), tween(900), label = "intensity")
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = center
        // Outer halo
        drawCircle(
            Brush.radialGradient(
                listOf(primary.copy(alpha = 0.45f * animatedIntensity), secondary.copy(alpha = 0.18f * animatedIntensity), AuraColors.Transparent),
                center = c, radius = r * breath
            ),
            radius = r * breath, center = c
        )
        // Rotating colour blobs
        rotate(spin, c) {
            for (i in 0 until 3) {
                val angle = i * 120f * (PI / 180f).toFloat()
                val blobCenter = Offset(c.x + cos(angle) * r * 0.22f, c.y + sin(angle) * r * 0.22f)
                val color = if (i % 2 == 0) primary else secondary
                drawCircle(
                    Brush.radialGradient(listOf(color.copy(alpha = 0.75f), AuraColors.Transparent), center = blobCenter, radius = r * 0.55f),
                    radius = r * 0.55f, center = blobCenter
                )
            }
        }
        // Sweep ring
        rotate(-spin * 1.5f, c) {
            drawCircle(
                Brush.sweepGradient(listOf(primary, secondary, AuraColors.Transparent, primary), center = c),
                radius = r * 0.62f * breath, center = c,
                style = Stroke(width = 2.dp.toPx() + 3.dp.toPx() * animatedIntensity)
            )
        }
        // Core
        drawCircle(
            Brush.radialGradient(listOf(AuraColors.Star.copy(alpha = 0.9f), primary.copy(alpha = 0.6f), AuraColors.Transparent), center = c, radius = r * 0.32f),
            radius = r * 0.32f, center = c
        )
    }
}

/** Frosted glass card. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, label = "cardPress")
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier
            .scale(scale)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(AuraColors.GlassTop, AuraColors.GlassBottom)))
            .border(1.dp, AuraColors.GlassBorder, shape)
            .then(if (onClick != null) Modifier.clickable(interaction, indication = null, onClick = onClick) else Modifier)
            .padding(18.dp),
        content = content,
    )
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    colors: List<Color> = AuraColors.BrandGradient,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, label = "btnPress")
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier
            .scale(scale)
            .height(54.dp)
            .clip(shape)
            .background(Brush.horizontalGradient(if (enabled) colors else colors.map { it.copy(alpha = 0.3f) }))
            .clickable(interaction, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = AuraColors.Night, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = AuraColors.Night)
    }
}

/** Circular progress ring with a glowing rotating gradient. */
@Composable
fun ScanRing(progress: Float, modifier: Modifier = Modifier, stroke: Dp = 8.dp, colors: List<Color> = AuraColors.ScanGradient) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), tween(250), label = "ring")
    val transition = rememberInfiniteTransition(label = "ringSpin")
    val spin by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(4000, easing = LinearEasing)), label = "spin")
    Canvas(modifier) {
        val s = stroke.toPx()
        val arcSize = Size(size.width - s, size.height - s)
        val topLeft = Offset(s / 2, s / 2)
        drawArc(AuraColors.GlassTop, 0f, 360f, false, topLeft, arcSize, style = Stroke(s))
        rotate(spin) {
            drawArc(
                Brush.sweepGradient(colors),
                -90f - spin, 360f * animated, false, topLeft, arcSize,
                style = Stroke(s, cap = StrokeCap.Round)
            )
        }
    }
}

/** Small animated gauge used for strength and energy. */
@Composable
fun GaugeRing(value: Int, label: String, color: Color, modifier: Modifier = Modifier) {
    val animated by animateFloatAsState(value / 100f, tween(1400, easing = FastOutSlowInEasing), label = "gauge")
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(110.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val s = 10.dp.toPx()
                val arc = Size(size.width - s, size.height - s)
                val tl = Offset(s / 2, s / 2)
                drawArc(AuraColors.GlassTop, 135f, 270f, false, tl, arc, style = Stroke(s, cap = StrokeCap.Round))
                drawArc(
                    Brush.sweepGradient(listOf(color.copy(alpha = 0.4f), color, color.copy(alpha = 0.4f))),
                    135f, 270f * animated, false, tl, arc, style = Stroke(s, cap = StrokeCap.Round)
                )
            }
            Text(
                "${(animated * 100).toInt()}",
                style = MaterialTheme.typography.headlineSmall,
                color = AuraColors.TextPrimary,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = AuraColors.TextSecondary)
    }
}

/** Compact pill showing one live reading. */
@Composable
fun LiveChip(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .clip(shape)
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.35f), shape)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = AuraColors.TextPrimary, maxLines = 1)
        Text(label, style = MaterialTheme.typography.bodySmall, color = AuraColors.TextSecondary, maxLines = 1)
    }
}

@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.18f))
            .border(1.dp, color.copy(alpha = 0.5f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        style = MaterialTheme.typography.labelSmall,
        color = color,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier.padding(bottom = 10.dp),
        style = MaterialTheme.typography.labelSmall,
        color = AuraColors.TextSecondary,
    )
}

@Composable
fun ScreenTopBar(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, actions: @Composable () -> Unit = {}) {
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), tint = AuraColors.TextPrimary)
        }
        Text(title, style = MaterialTheme.typography.titleLarge, color = AuraColors.TextPrimary, modifier = Modifier.weight(1f))
        actions()
    }
}

/** Staggered fade + slide entrance. */
@Composable
fun AppearIn(index: Int = 0, content: @Composable () -> Unit) {
    val state = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = state,
        enter = fadeIn(tween(500, delayMillis = index * 80)) +
            slideInVertically(tween(550, delayMillis = index * 80, easing = FastOutSlowInEasing)) { it / 3 },
    ) { content() }
}

/** Expanding ripple rings (used for touch and radar effects). */
@Composable
fun PulseRings(color: Color, modifier: Modifier = Modifier, rings: Int = 3, durationMs: Int = 2400) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val t by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(durationMs, easing = LinearEasing)), label = "t")
    Canvas(modifier) {
        val maxR = size.minDimension / 2f
        for (i in 0 until rings) {
            val p = (t + i.toFloat() / rings) % 1f
            drawCircle(color.copy(alpha = (1f - p) * 0.6f), radius = maxR * p, style = Stroke(2.dp.toPx()))
        }
    }
}
