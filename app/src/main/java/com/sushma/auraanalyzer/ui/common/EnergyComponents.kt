package com.sushma.auraanalyzer.ui.common

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sushma.auraanalyzer.R
import com.sushma.auraanalyzer.data.model.AuraVerdict
import com.sushma.auraanalyzer.ui.theme.AuraColors

/** Big animated "Good aura / Balanced aura / Bad aura" banner. */
@Composable
fun VerdictBanner(verdict: AuraVerdict, modifier: Modifier = Modifier) {
    val colors = verdict.gradient
    val transition = rememberInfiniteTransition(label = "verdict")
    val glow by transition.animateFloat(
        0.55f, 1f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "glow"
    )
    val iconScale by transition.animateFloat(
        0.92f, 1.08f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "icon"
    )
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.horizontalGradient(colors.map { it.copy(alpha = 0.22f * glow) }))
            .border(1.5.dp, Brush.horizontalGradient(colors), shape)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(58.dp)
                .scale(iconScale)
                .clip(CircleShape)
                .background(Brush.radialGradient(colors)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(verdict.icon, null, tint = AuraColors.Night, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(verdict.label), style = MaterialTheme.typography.headlineSmall, color = verdict.color)
            Spacer(Modifier.height(2.dp))
            Text(stringResource(verdict.description), style = MaterialTheme.typography.bodySmall, color = AuraColors.TextSecondary)
        }
    }
}

/** Animated split bar: positive energy (left) vs negative energy (right). */
@Composable
fun EnergyBalanceBar(positive: Int, modifier: Modifier = Modifier) {
    val share by animateFloatAsState(positive / 100f, tween(1400, easing = FastOutSlowInEasing), label = "share")
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.percent_value, (share * 100).toInt()), style = MaterialTheme.typography.headlineSmall, color = AuraColors.Positive)
                Text(stringResource(R.string.result_positive), style = MaterialTheme.typography.bodySmall, color = AuraColors.TextSecondary)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(stringResource(R.string.percent_value, 100 - (share * 100).toInt()), style = MaterialTheme.typography.headlineSmall, color = AuraColors.Low)
                Text(stringResource(R.string.result_negative), style = MaterialTheme.typography.bodySmall, color = AuraColors.TextSecondary)
            }
        }
        Spacer(Modifier.height(10.dp))
        Canvas(Modifier.fillMaxWidth().height(16.dp)) {
            val r = CornerRadius(size.height / 2, size.height / 2)
            drawRoundRect(AuraColors.EnergyTrack, cornerRadius = r)
            val split = size.width * share
            drawRoundRect(
                Brush.horizontalGradient(AuraColors.GoodGradient, endX = split.coerceAtLeast(1f)),
                size = Size(split, size.height), cornerRadius = r,
            )
            drawRoundRect(
                Brush.horizontalGradient(AuraColors.BadGradient.reversed(), startX = split, endX = size.width),
                topLeft = Offset(split, 0f), size = Size(size.width - split, size.height), cornerRadius = r,
            )
            // Divider glow at the split point
            drawCircle(AuraColors.Star, radius = size.height * 0.45f, center = Offset(split, size.height / 2))
        }
    }
}
