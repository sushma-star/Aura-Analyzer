package com.sushma.auraanalyzer.ui.result

import android.graphics.BitmapFactory
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.Download
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.sushma.auraanalyzer.ui.common.rememberPhoto
import com.sushma.auraanalyzer.ui.scan.camera.AuraPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.sushma.auraanalyzer.AppContainer
import com.sushma.auraanalyzer.R
import com.sushma.auraanalyzer.data.model.AuraColor
import com.sushma.auraanalyzer.data.model.AuraVerdict
import com.sushma.auraanalyzer.data.model.ScanRecord
import com.sushma.auraanalyzer.ui.common.AppearIn
import com.sushma.auraanalyzer.ui.common.AuraOrb
import com.sushma.auraanalyzer.ui.common.CosmicBackground
import com.sushma.auraanalyzer.ui.common.EnergyBalanceBar
import com.sushma.auraanalyzer.ui.common.VerdictBanner
import com.sushma.auraanalyzer.ui.common.gradient
import com.sushma.auraanalyzer.ui.common.GaugeRing
import com.sushma.auraanalyzer.ui.common.GlassCard
import com.sushma.auraanalyzer.ui.common.GradientButton
import com.sushma.auraanalyzer.ui.common.Pill
import com.sushma.auraanalyzer.ui.common.ScreenTopBar
import com.sushma.auraanalyzer.ui.common.SectionTitle
import com.sushma.auraanalyzer.ui.common.appViewModel
import com.sushma.auraanalyzer.ui.common.color
import com.sushma.auraanalyzer.ui.common.formatValue
import com.sushma.auraanalyzer.ui.common.icon
import com.sushma.auraanalyzer.ui.common.info
import com.sushma.auraanalyzer.ui.common.label
import com.sushma.auraanalyzer.ui.common.meaning
import com.sushma.auraanalyzer.ui.theme.AuraColors
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

class ResultViewModel(private val app: AppContainer, private val id: String) : ViewModel() {
    val record: StateFlow<ScanRecord?> = app.history.record(id)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun rename(name: String) = viewModelScope.launch { app.history.rename(id, name.trim()) }
    fun delete(onDone: () -> Unit) = viewModelScope.launch { app.history.delete(id); onDone() }
}

@Composable
fun ResultScreen(
    id: String,
    onBack: () -> Unit,
    onScanAgain: () -> Unit,
    onHistory: () -> Unit,
) {
    val vm = appViewModel(key = id) { ResultViewModel(it, id) }
    val record by vm.record.collectAsStateWithLifecycle()
    var renaming by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    CosmicBackground {
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            ScreenTopBar(stringResource(R.string.result_title), onBack) {
                if (record != null) {
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.delete), tint = AuraColors.TextSecondary)
                    }
                }
            }
            val r = record
            if (r == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.result_not_found), color = AuraColors.TextSecondary)
                }
            } else {
                ResultContent(r, onEdit = { renaming = true }, onScanAgain = onScanAgain, onHistory = onHistory)
            }
        }
    }

    val r = record
    if (renaming && r != null) {
        var text by remember { mutableStateOf(r.name) }
        AlertDialog(
            onDismissRequest = { renaming = false },
            title = { Text(stringResource(R.string.result_rename)) },
            text = {
                OutlinedTextField(text, { text = it }, label = { Text(stringResource(R.string.result_name_label)) }, singleLine = true)
            },
            confirmButton = {
                TextButton(enabled = text.isNotBlank(), onClick = { vm.rename(text); renaming = false }) {
                    Text(stringResource(R.string.result_save))
                }
            },
            dismissButton = { TextButton(onClick = { renaming = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (confirmDelete && r != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.history_delete_title)) },
            text = { Text(stringResource(R.string.history_delete_body, r.name)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; vm.delete(onBack) }) {
                    Text(stringResource(R.string.delete), color = AuraColors.Low)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun ResultContent(r: ScanRecord, onEdit: () -> Unit, onScanAgain: () -> Unit, onHistory: () -> Unit) {
    val aura = r.aura
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val photo by rememberPhoto(r.photoPath)
        AppearIn(0) {
            val p = photo
            if (p != null) {
                AuraPhotoCard(p, aura.primary.color, aura.secondary.color, r.photoPath!!)
            } else {
                Box(contentAlignment = Alignment.Center) {
                    AuraOrb(aura.primary.color, aura.secondary.color, size = 260.dp, intensity = aura.strength / 100f)
                }
            }
        }
        AppearIn(1) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(r.name, style = MaterialTheme.typography.headlineSmall)
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, stringResource(R.string.result_rename), tint = AuraColors.TextSecondary, modifier = Modifier.size(18.dp))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(r.type.icon, null, tint = AuraColors.TextMuted, modifier = Modifier.size(16.dp))
                    Text(
                        "${stringResource(r.type.label)} · ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(r.timestamp))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AuraColors.TextMuted,
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // ---------- Good / bad aura + positive vs negative energy ----------
        AppearIn(2) {
            Column {
                VerdictBanner(aura.verdict)
                Spacer(Modifier.height(12.dp))
                GlassCard(Modifier.fillMaxWidth()) {
                    SectionTitle(stringResource(R.string.result_energy_balance))
                    EnergyBalanceBar(aura.positiveEnergy)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---------- Symbolic section ----------
        AppearIn(3) {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = AuraColors.Gold, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.result_symbolic_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.result_aura_tone), style = MaterialTheme.typography.bodyMedium, color = AuraColors.TextSecondary, modifier = Modifier.weight(1f))
                    Pill(stringResource(aura.tone.label), aura.tone.color)
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    GaugeRing(aura.strength, stringResource(R.string.result_strength), aura.primary.color)
                    GaugeRing(aura.energy, stringResource(R.string.result_energy), aura.secondary.color)
                }
                Spacer(Modifier.height(16.dp))
                SectionTitle(stringResource(R.string.result_colors))
                AuraColorRow(aura.primary, stringResource(R.string.result_primary))
                Spacer(Modifier.height(10.dp))
                AuraColorRow(aura.secondary, stringResource(R.string.result_secondary))
                if (aura.reasons.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    SectionTitle(stringResource(R.string.result_why))
                    aura.reasons.forEach { reason ->
                        Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(reason.color.color))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                stringResource(R.string.result_reason, stringResource(reason.color.label), stringResource(reason.trait.label), reason.value),
                                style = MaterialTheme.typography.bodyMedium,
                                color = AuraColors.TextSecondary,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(stringResource(R.string.result_symbolic_note), style = MaterialTheme.typography.bodySmall, color = AuraColors.TextMuted)
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---------- Tips to keep / lift the aura ----------
        if (aura.tips.isNotEmpty()) {
            AppearIn(3) {
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Spa, null, tint = aura.verdict.color, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(if (aura.verdict == AuraVerdict.GOOD) R.string.result_tips_good else R.string.result_tips_lift),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    aura.tips.forEach { tip ->
                        Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                            Box(
                                Modifier
                                    .padding(top = 6.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(androidx.compose.ui.graphics.Brush.linearGradient(aura.verdict.gradient))
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(stringResource(tip.label), style = MaterialTheme.typography.bodyMedium, color = AuraColors.TextSecondary)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        // ---------- Physical section ----------
        AppearIn(3) {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Science, null, tint = AuraColors.Cyan, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.result_physical_title), style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.result_physical_note), style = MaterialTheme.typography.bodySmall, color = AuraColors.TextMuted)
                Spacer(Modifier.height(10.dp))
                r.measurements.forEachIndexed { index, m ->
                    if (index > 0) HorizontalDivider(color = AuraColors.GlassTop)
                    val info = m.key.info
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(info.label), style = MaterialTheme.typography.bodyMedium, color = AuraColors.TextSecondary, modifier = Modifier.weight(1f))
                        Text(
                            "${formatValue(m.value, info.decimals)} ${stringResource(info.unit)}".trim(),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        AppearIn(4) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GradientButton(stringResource(R.string.result_scan_again), onScanAgain, Modifier.weight(1f), icon = Icons.Rounded.Refresh)
                GradientButton(
                    stringResource(R.string.result_history), onHistory, Modifier.weight(1f),
                    icon = Icons.AutoMirrored.Rounded.List, colors = AuraColors.GoldGradient,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = AuraColors.TextMuted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun AuraPhotoCard(photo: ImageBitmap, primary: Color, secondary: Color, path: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<Int?>(null) }
    val transition = rememberInfiniteTransition(label = "photoGlow")
    val spin by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "spin")
    val shape = RoundedCornerShape(28.dp)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .padding(top = 8.dp)
                .fillMaxWidth(0.82f)
                .aspectRatio(photo.width.toFloat() / photo.height.coerceAtLeast(1))
                .drawBehind {
                    rotate(spin) {
                        drawCircle(
                            Brush.sweepGradient(listOf(primary, secondary, primary)),
                            radius = size.maxDimension * 0.75f,
                            alpha = 0.35f,
                        )
                    }
                }
                .padding(3.dp)
                .clip(shape)
                .border(2.dp, Brush.linearGradient(listOf(primary, secondary)), shape)
        ) {
            Image(photo, stringResource(R.string.result_photo), Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    BitmapFactory.decodeFile(path)?.let { AuraPhoto.saveToGallery(context, it) } ?: false
                }
                message = if (ok) R.string.photo_saved else R.string.photo_failed
            }
        }) {
            Icon(Icons.Rounded.Download, null, tint = AuraColors.Cyan, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(message?.let { stringResource(it) } ?: stringResource(R.string.result_save_gallery), color = AuraColors.Cyan)
        }
    }
}

@Composable
private fun AuraColorRow(color: AuraColor, role: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(color.color, color.color.copy(alpha = 0.2f))))
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(color.label), style = MaterialTheme.typography.titleMedium, color = color.color)
            Text(stringResource(color.meaning), style = MaterialTheme.typography.bodySmall, color = AuraColors.TextSecondary)
        }
        Text(role, style = MaterialTheme.typography.labelSmall, color = AuraColors.TextMuted)
    }
}
