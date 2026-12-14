package com.sushma.auraanalyzer.ui.scan.nearby

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sushma.auraanalyzer.R
import com.sushma.auraanalyzer.data.model.MeasureKey
import com.sushma.auraanalyzer.ui.common.CosmicBackground
import com.sushma.auraanalyzer.ui.common.GradientButton
import com.sushma.auraanalyzer.ui.common.LiveChip
import com.sushma.auraanalyzer.ui.common.ScanRing
import com.sushma.auraanalyzer.ui.common.ScreenTopBar
import com.sushma.auraanalyzer.ui.common.SectionTitle
import com.sushma.auraanalyzer.ui.common.appViewModel
import com.sushma.auraanalyzer.ui.common.formatValue
import com.sushma.auraanalyzer.ui.common.info
import com.sushma.auraanalyzer.ui.theme.AuraColors

@Composable
fun NearbyScanScreen(onBack: () -> Unit, onFinished: (String) -> Unit) {
    val vm = appViewModel { NearbyScanViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.resultId) { state.resultId?.let(onFinished) }

    CosmicBackground {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ScreenTopBar(stringResource(R.string.mode_nearby), onBack)
            Spacer(Modifier.height(8.dp))

            Box(Modifier.size(300.dp), contentAlignment = Alignment.Center) {
                Radar(near = state.near, modifier = Modifier.size(260.dp))
                if (state.phase != NearbyPhase.ARMED) ScanRing(state.progress, Modifier.size(296.dp))
            }

            AnimatedContent(state.phase, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "status") { phase ->
                Text(
                    stringResource(
                        when (phase) {
                            NearbyPhase.ARMED -> if (state.hasProximity) R.string.nearby_armed else R.string.nearby_no_sensor
                            NearbyPhase.SCANNING -> R.string.nearby_scanning
                            NearbyPhase.SAVING, NearbyPhase.DONE -> R.string.scan_saving
                        }
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }
            if (state.phase == NearbyPhase.ARMED && state.hasProximity) {
                Text(
                    stringResource(R.string.nearby_armed_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = AuraColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 6.dp),
                )
            }
            if (state.phase != NearbyPhase.ARMED) {
                Text(
                    stringResource(R.string.scan_progress, (state.progress * 100).toInt()),
                    style = MaterialTheme.typography.labelLarge,
                    color = AuraColors.Cyan,
                )
            }

            Spacer(Modifier.height(20.dp))
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                SectionTitle(stringResource(R.string.scan_live_readings))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiveChip(
                        stringResource(MeasureKey.PROXIMITY_NEAR.info.label),
                        if (!state.hasProximity) stringResource(R.string.sensor_missing)
                        else stringResource(if (state.near) R.string.nearby_distance_near else R.string.nearby_distance_far) +
                            (state.distanceCm?.let { " · ${formatValue(it, 0)} ${stringResource(R.string.unit_cm)}" } ?: ""),
                        if (state.near) AuraColors.Gold else AuraColors.Cyan,
                        Modifier.weight(1f),
                    )
                    LiveChip(
                        stringResource(MeasureKey.AMBIENT_LIGHT.info.label),
                        state.lux?.let { "${formatValue(it, 0)} ${stringResource(R.string.unit_lux)}" } ?: stringResource(R.string.sensor_missing),
                        AuraColors.Primary,
                        Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                LiveChip(
                    stringResource(MeasureKey.MAGNETIC_FIELD.info.label),
                    state.magneticField?.let { "${formatValue(it, 1)} ${stringResource(R.string.unit_micro_tesla)}" }
                        ?: stringResource(R.string.sensor_missing),
                    AuraColors.Rose,
                    Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(20.dp))
                AnimatedVisibility(state.phase == NearbyPhase.ARMED) {
                    GradientButton(
                        stringResource(R.string.nearby_start_manual),
                        vm::startScan,
                        Modifier.fillMaxWidth(),
                        icon = Icons.Rounded.PlayArrow,
                        colors = AuraColors.GoldGradient,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Sweeping radar; lights up gold when something is near the proximity sensor. */
@Composable
private fun Radar(near: Boolean, modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "radar")
    val sweep by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "sweep")
    val color by animateColorAsState(if (near) AuraColors.Gold else AuraColors.Cyan, label = "radarColor")
    Canvas(modifier) {
        val r = size.minDimension / 2f
        for (i in 1..4) drawCircle(color.copy(alpha = 0.18f), radius = r * i / 4f, style = Stroke(1.dp.toPx()))
        drawLine(color.copy(alpha = 0.15f), Offset(center.x - r, center.y), Offset(center.x + r, center.y))
        drawLine(color.copy(alpha = 0.15f), Offset(center.x, center.y - r), Offset(center.x, center.y + r))
        rotate(sweep) {
            drawCircle(
                Brush.sweepGradient(listOf(color.copy(alpha = 0f), color.copy(alpha = 0f), color.copy(alpha = 0.45f)), center),
                radius = r,
            )
            drawLine(color, center, Offset(center.x + r, center.y), strokeWidth = 2.dp.toPx())
        }
        if (near) {
            drawCircle(
                Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center = center, radius = r * 0.35f),
                radius = r * 0.35f,
            )
        }
    }
}
