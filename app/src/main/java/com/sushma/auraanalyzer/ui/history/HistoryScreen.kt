package com.sushma.auraanalyzer.ui.history

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.layout.ContentScale
import com.sushma.auraanalyzer.ui.common.rememberPhoto
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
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
import com.sushma.auraanalyzer.ui.common.CosmicBackground
import com.sushma.auraanalyzer.ui.common.GlassCard
import com.sushma.auraanalyzer.ui.common.Pill
import com.sushma.auraanalyzer.ui.common.ScreenTopBar
import com.sushma.auraanalyzer.ui.common.appViewModel
import com.sushma.auraanalyzer.ui.common.color
import com.sushma.auraanalyzer.ui.common.icon
import com.sushma.auraanalyzer.ui.common.label
import com.sushma.auraanalyzer.ui.theme.AuraColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

class HistoryViewModel(private val app: AppContainer) : ViewModel() {
    val query = MutableStateFlow("")
    val filter = MutableStateFlow<ScanType?>(null)
    val verdictFilter = MutableStateFlow<AuraVerdict?>(null)

    val records: StateFlow<List<ScanRecord>> = combine(app.history.records, query, filter, verdictFilter) { list, q, f, v ->
        list.filter {
            (f == null || it.type == f) &&
                (v == null || it.aura.verdict == v) &&
                (q.isBlank() || it.name.contains(q.trim(), ignoreCase = true))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun delete(id: String) = viewModelScope.launch { app.history.delete(id) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(onBack: () -> Unit, onOpen: (String) -> Unit) {
    val vm = appViewModel { HistoryViewModel(it) }
    val records by vm.records.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val verdictFilter by vm.verdictFilter.collectAsStateWithLifecycle()
    var toDelete by remember { mutableStateOf<ScanRecord?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AuraColors.Primary,
        unfocusedBorderColor = AuraColors.GlassBorder,
        focusedContainerColor = AuraColors.GlassBottom,
        unfocusedContainerColor = AuraColors.GlassBottom,
    )
    val fieldShape = RoundedCornerShape(16.dp)

    CosmicBackground {
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            ScreenTopBar(stringResource(R.string.history_title), onBack)
            Column(Modifier.padding(horizontal = 20.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { vm.query.value = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.history_search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                )
                Spacer(Modifier.height(10.dp))
                FilterDropdown(
                    label = stringResource(R.string.history_filter),
                    selected = filter?.let { stringResource(it.label) } ?: stringResource(R.string.history_filter_all),
                    options = listOf(null) + ScanType.entries,
                    optionLabel = { type -> type?.let { stringResource(it.label) } ?: stringResource(R.string.history_filter_all) },
                    onSelect = { vm.filter.value = it },
                    shape = fieldShape,
                    colors = fieldColors,
                )
                Spacer(Modifier.height(10.dp))
                FilterDropdown(
                    label = stringResource(R.string.history_filter_aura),
                    selected = verdictFilter?.let { stringResource(it.label) } ?: stringResource(R.string.history_filter_aura_all),
                    options = listOf(null) + AuraVerdict.entries,
                    optionLabel = { v -> v?.let { stringResource(it.label) } ?: stringResource(R.string.history_filter_aura_all) },
                    onSelect = { vm.verdictFilter.value = it },
                    shape = fieldShape,
                    colors = fieldColors,
                )
            }
            if (records.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.history_empty), color = AuraColors.TextSecondary)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(records, key = { _, r -> r.id }) { index, record ->
                        AppearIn(index.coerceAtMost(8)) {
                            HistoryCard(record, onClick = { onOpen(record.id) }, onDelete = { toDelete = record })
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { record ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(stringResource(R.string.history_delete_title)) },
            text = { Text(stringResource(R.string.history_delete_body, record.name)) },
            confirmButton = {
                TextButton(onClick = { vm.delete(record.id); toDelete = null }) {
                    Text(stringResource(R.string.delete), color = AuraColors.Low)
                }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
fun HistoryCard(record: ScanRecord, onClick: () -> Unit, onDelete: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    val aura = record.aura
    GlassCard(modifier.fillMaxWidth().animateContentSize(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val photo by rememberPhoto(record.photoPath, maxSize = 200)
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(aura.primary.color, aura.secondary.color, aura.secondary.color.copy(alpha = 0.2f))))
                    .padding(if (photo != null) 2.dp else 0.dp)
                    .clip(CircleShape)
            ) {
                photo?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(record.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(record.type.icon, null, tint = AuraColors.TextMuted, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(record.timestamp)),
                        style = MaterialTheme.typography.bodySmall,
                        color = AuraColors.TextMuted,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill(stringResource(aura.verdict.label), aura.verdict.color)
                    Pill(stringResource(R.string.percent_value, aura.positiveEnergy) + " " + stringResource(R.string.result_positive), AuraColors.Positive)
                }
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.delete), tint = AuraColors.TextMuted)
                }
            }
        }
    }
}

/** Same-height dropdown used for every filter in the app. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> FilterDropdown(
    label: String,
    selected: String,
    options: List<T>,
    optionLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    shape: androidx.compose.ui.graphics.Shape,
    colors: androidx.compose.material3.TextFieldColors,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            shape = shape,
            colors = colors,
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = { onSelect(option); expanded = false },
                )
            }
        }
    }
}
