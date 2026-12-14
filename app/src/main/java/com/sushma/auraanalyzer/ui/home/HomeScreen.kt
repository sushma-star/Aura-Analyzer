package com.sushma.auraanalyzer.ui.home

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.sushma.auraanalyzer.AppContainer
import com.sushma.auraanalyzer.R
import com.sushma.auraanalyzer.data.model.AuraVerdict
import com.sushma.auraanalyzer.data.model.ScanRecord
import com.sushma.auraanalyzer.data.model.ScanType
import com.sushma.auraanalyzer.ui.common.AppearIn
import com.sushma.auraanalyzer.ui.common.AuraOrb
import com.sushma.auraanalyzer.ui.common.CosmicBackground
import com.sushma.auraanalyzer.ui.common.GlassCard
import com.sushma.auraanalyzer.ui.common.Pill
import com.sushma.auraanalyzer.ui.common.SectionTitle
import com.sushma.auraanalyzer.ui.common.appViewModel
import com.sushma.auraanalyzer.ui.common.color
import com.sushma.auraanalyzer.ui.common.icon
import com.sushma.auraanalyzer.ui.common.label
import com.sushma.auraanalyzer.ui.history.HistoryCard
import com.sushma.auraanalyzer.ui.theme.AuraColors
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

class HomeViewModel(app: AppContainer) : ViewModel() {
    val records: StateFlow<List<ScanRecord>> = app.history.records
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val hasProximity = app.sensors.hasProximity
    val hasMagnetometer = app.sensors.hasMagnetometer
}

@Composable
fun HomeScreen(onScan: (ScanType) -> Unit, onOpen: (String) -> Unit, onHistory: () -> Unit) {
    val vm = appViewModel { HomeViewModel(it) }
    val records by vm.records.collectAsStateWithLifecycle()
    val last = records.firstOrNull()

    val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> R.string.home_greeting_morning
        in 12..16 -> R.string.home_greeting_afternoon
        else -> R.string.home_greeting_evening
    }

    CosmicBackground {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(greeting), style = MaterialTheme.typography.bodyLarge, color = AuraColors.TextSecondary)
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall)
                }
                IconButton(onClick = onHistory) {
                    Icon(Icons.Rounded.History, stringResource(R.string.history_title), tint = AuraColors.TextPrimary)
                }
            }
            Text(stringResource(R.string.app_subtitle), style = MaterialTheme.typography.bodyMedium, color = AuraColors.TextMuted)

            // Hero orb shows the latest reading's colours
            AppearIn(0) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                        AuraOrb(
                            primary = last?.aura?.primary?.color ?: AuraColors.Primary,
                            secondary = last?.aura?.secondary?.color ?: AuraColors.Cyan,
                            size = 230.dp,
                            intensity = (last?.aura?.strength ?: 60) / 100f,
                        )
                    }
                    if (last != null) {
                        Text(stringResource(R.string.home_last_reading), style = MaterialTheme.typography.labelSmall, color = AuraColors.TextMuted)
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(last.name, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.width(8.dp))
                            Pill(stringResource(last.aura.verdict.label), last.aura.verdict.color)
                        }
                    } else {
                        Text(
                            stringResource(R.string.home_no_reading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AuraColors.TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            SectionTitle(stringResource(R.string.home_choose_scan))

            AppearIn(1) {
                ModeCard(ScanType.TOUCH, R.string.mode_touch_desc, listOf(AuraColors.Primary, AuraColors.Cyan), available = true) { onScan(ScanType.TOUCH) }
            }
            Spacer(Modifier.height(12.dp))
            AppearIn(2) {
                ModeCard(ScanType.CAMERA, R.string.mode_camera_desc, listOf(AuraColors.Gold, AuraColors.Rose), available = true) { onScan(ScanType.CAMERA) }
            }
            Spacer(Modifier.height(12.dp))
            AppearIn(3) {
                ModeCard(ScanType.NEARBY, R.string.mode_nearby_desc, listOf(AuraColors.Cyan, AuraColors.Positive), available = vm.hasProximity) { onScan(ScanType.NEARBY) }
            }

            if (records.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        SectionTitle(stringResource(R.string.home_recent))
                    }
                    TextButton(onClick = onHistory) {
                        Text(stringResource(R.string.home_view_all), color = AuraColors.Cyan)
                    }
                }
                Text(
                    stringResource(
                        R.string.home_aura_summary,
                        records.count { it.aura.verdict == AuraVerdict.GOOD },
                        records.count { it.aura.verdict == AuraVerdict.BALANCED },
                        records.count { it.aura.verdict == AuraVerdict.BAD },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = AuraColors.TextSecondary,
                )
                Text(
                    stringResource(R.string.home_total_scans, records.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = AuraColors.TextMuted,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                records.take(3).forEachIndexed { index, record ->
                    AppearIn(4 + index) {
                        HistoryCard(record, onClick = { onOpen(record.id) }, modifier = Modifier.padding(bottom = 12.dp))
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = AuraColors.TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ModeCard(type: ScanType, descRes: Int, colors: List<Color>, available: Boolean, onClick: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(colors)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(type.icon, null, tint = AuraColors.Night, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(type.label), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(stringResource(descRes), style = MaterialTheme.typography.bodySmall, color = AuraColors.TextSecondary)
                if (!available) {
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(R.string.sensor_missing), style = MaterialTheme.typography.labelSmall, color = AuraColors.Low)
                }
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = colors.first())
        }
    }
}
