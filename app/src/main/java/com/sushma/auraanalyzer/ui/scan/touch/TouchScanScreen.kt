package com.sushma.auraanalyzer.ui.scan.touch

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sushma.auraanalyzer.R
import com.sushma.auraanalyzer.data.model.MeasureKey
import com.sushma.auraanalyzer.ui.common.AppearIn
import com.sushma.auraanalyzer.ui.common.CosmicBackground
import com.sushma.auraanalyzer.ui.common.LiveChip
import com.sushma.auraanalyzer.ui.common.PulseRings
import com.sushma.auraanalyzer.ui.common.ScanRing
import com.sushma.auraanalyzer.ui.common.ScreenTopBar
import com.sushma.auraanalyzer.ui.common.SectionTitle
import com.sushma.auraanalyzer.ui.common.appViewModel
import com.sushma.auraanalyzer.ui.common.formatValue
import com.sushma.auraanalyzer.ui.common.info
import com.sushma.auraanalyzer.ui.theme.AuraColors

@Composable
fun TouchScanScreen(onBack: () -> Unit, onFinished: (String) -> Unit) {
    val vm = appViewModel { TouchScanViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.resultId) { state.resultId?.let(onFinished) }

    val active = state.phase == TouchPhase.SCANNING
    val padScale by animateFloatAsState(if (active) 1.06f else 1f, label = "pad")

    CosmicBackground {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ScreenTopBar(stringResource(R.string.mode_touch), onBack)
            Spacer(Modifier.height(12.dp))

            AnimatedContent(
                targetState = state.phase,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "hint",
            ) { phase ->
                Text(
                    stringResource(
                        when (phase) {
                            TouchPhase.IDLE -> R.string.touch_hint_idle
                            TouchPhase.SCANNING -> R.string.touch_hint_scanning
                            TouchPhase.PAUSED -> R.string.touch_hint_paused
                            TouchPhase.SAVING -> R.string.scan_saving
                            TouchPhase.DONE -> R.string.touch_hint_done
                        }
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = AuraColors.TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }

            Spacer(Modifier.height(28.dp))

            Box(Modifier.size(300.dp), contentAlignment = Alignment.Center) {
                if (active) PulseRings(AuraColors.Cyan, Modifier.fillMaxSize())
                ScanRing(state.progress, Modifier.size(250.dp))
                Box(
                    Modifier
                        .size(210.dp)
                        .scale(padScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    AuraColors.Primary.copy(alpha = if (active) 0.55f else 0.25f),
                                    AuraColors.NightMid,
                                )
                            )
                        )
                        .border(1.dp, AuraColors.GlassBorder, CircleShape)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                vm.onFingerDown(Offset(down.position.x / density, down.position.y / density), down.pressure)
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    vm.onFingerMove(Offset(change.position.x / density, change.position.y / density), change.pressure)
                                    change.consume()
                                }
                                vm.onFingerUp()
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Fingerprint, null,
                        tint = if (active) AuraColors.Cyan else AuraColors.TextSecondary,
                        modifier = Modifier.size(110.dp),
                    )
                }
                Text(
                    stringResource(R.string.scan_progress, (state.progress * 100).toInt().coerceAtMost(100)),
                    style = MaterialTheme.typography.labelLarge,
                    color = AuraColors.Cyan,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            Spacer(Modifier.height(28.dp))

            AppearIn(1) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                    SectionTitle(stringResource(R.string.scan_live_readings))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiveChip(
                            stringResource(MeasureKey.TOUCH_PRESSURE.info.label),
                            formatValue(state.pressure, 2),
                            AuraColors.Primary, Modifier.weight(1f),
                        )
                        LiveChip(
                            stringResource(MeasureKey.TOUCH_STEADINESS.info.label),
                            "${state.steadiness.toInt()}${stringResource(R.string.unit_percent)}",
                            AuraColors.Cyan, Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiveChip(
                            stringResource(MeasureKey.DEVICE_STILLNESS.info.label),
                            "${state.stillness.toInt()}${stringResource(R.string.unit_percent)}",
                            AuraColors.Gold, Modifier.weight(1f),
                        )
                        LiveChip(
                            stringResource(MeasureKey.MAGNETIC_FIELD.info.label),
                            state.magneticField?.let { "${formatValue(it, 1)} ${stringResource(R.string.unit_micro_tesla)}" }
                                ?: stringResource(R.string.sensor_missing),
                            AuraColors.Rose, Modifier.weight(1f),
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
