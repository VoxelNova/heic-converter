package com.voxelnova.heicconverter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.voxelnova.heicconverter.ConvertItem
import com.voxelnova.heicconverter.ConvertSettings
import com.voxelnova.heicconverter.FileNames
import com.voxelnova.heicconverter.ItemStatus
import com.voxelnova.heicconverter.R
import com.voxelnova.heicconverter.UiState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    state: UiState,
    settings: ConvertSettings,
    onPick: () -> Unit,
    onConvert: () -> Unit,
    onClear: () -> Unit,
    onShare: () -> Unit,
    onQuality: (Int) -> Unit,
    onKeepExif: (Boolean) -> Unit,
    privacyRequired: Boolean = false,
    onPrivacy: () -> Unit = {},
    adDebugStatus: String? = null,
) {
    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(R.string.screen_title)) }) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("list"),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SettingsCard(settings, enabled = !state.running, onQuality, onKeepExif) }
            item { Actions(state, onPick, onConvert, onClear, onShare) }
            if (state.items.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.empty_hint),
                        modifier = Modifier.fillMaxWidth().padding(top = 24.dp, start = 16.dp, end = 16.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(state.items, key = { it.id }) { ItemRow(it) }
            }
            if (privacyRequired) {
                item {
                    TextButton(onClick = onPrivacy, modifier = Modifier.fillMaxWidth().testTag("privacy")) {
                        Text(stringResource(R.string.privacy_settings))
                    }
                }
            }
            if (adDebugStatus != null) {
                item {
                    Text(
                        "DEBUG · $adDebugStatus",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    settings: ConvertSettings,
    enabled: Boolean,
    onQuality: (Int) -> Unit,
    onKeepExif: (Boolean) -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            // Local slider value so dragging is smooth; saved when released.
            var dragValue by remember(settings.quality) { mutableFloatStateOf(settings.quality.toFloat()) }
            Text(
                stringResource(R.string.quality_label, dragValue.roundToInt()),
                style = MaterialTheme.typography.titleMedium,
            )
            Slider(
                value = dragValue,
                onValueChange = { dragValue = it },
                onValueChangeFinished = { onQuality(dragValue.roundToInt()) },
                valueRange = FileNames.MIN_QUALITY.toFloat()..FileNames.MAX_QUALITY.toFloat(),
                enabled = enabled,
                modifier = Modifier.testTag("quality"),
            )
            Text(
                stringResource(R.string.quality_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.padding(top = 12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.keep_exif), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.keep_exif_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = settings.keepExif,
                    onCheckedChange = onKeepExif,
                    enabled = enabled,
                    modifier = Modifier.testTag("keepExif"),
                )
            }
        }
    }
}

@Composable
private fun Actions(
    state: UiState,
    onPick: () -> Unit,
    onConvert: () -> Unit,
    onClear: () -> Unit,
    onShare: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onPick,
            enabled = !state.running,
            modifier = Modifier.fillMaxWidth().testTag("pick"),
        ) { Text(stringResource(R.string.select_photos)) }

        if (state.pendingCount > 0 && !state.running) {
            FilledTonalButton(
                onClick = onConvert,
                modifier = Modifier.fillMaxWidth().testTag("convert"),
            ) { Text(stringResource(R.string.convert_n, state.pendingCount)) }
        }

        if (state.running) {
            val total = state.items.size.coerceAtLeast(1)
            Text(stringResource(R.string.converting_progress, state.finishedCount + 1, total))
            LinearProgressIndicator(
                progress = { state.finishedCount / total.toFloat() },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (!state.running && state.finishedCount > 0) {
            Text(
                stringResource(R.string.done_summary, state.doneCount, state.errorCount),
                style = MaterialTheme.typography.titleSmall,
            )
            if (state.doneCount > 0) {
                Text(
                    stringResource(R.string.saved_to, "Pictures/${FileNames.OUTPUT_FOLDER}"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.doneCount > 0) {
                    Button(onClick = onShare, modifier = Modifier.weight(1f).testTag("share")) {
                        Text(stringResource(R.string.share_jpgs))
                    }
                }
                OutlinedButton(onClick = onClear, modifier = Modifier.weight(1f).testTag("clear")) {
                    Text(stringResource(R.string.clear))
                }
            }
        }
    }
}

@Composable
private fun ItemRow(item: ConvertItem) {
    val colors = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (item.status == ItemStatus.ERROR) colors.errorContainer else colors.surfaceContainerHigh
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    item.name,
                    maxLines = 1,
                    overflow = TextOverflow.MiddleEllipsis,
                    fontWeight = FontWeight.Medium,
                )
                val status = when (item.status) {
                    ItemStatus.WAITING -> stringResource(R.string.status_waiting)
                    ItemStatus.CONVERTING -> stringResource(R.string.status_converting)
                    ItemStatus.DONE -> stringResource(R.string.status_done, FileNames.toJpgName(item.name))
                    ItemStatus.ERROR -> stringResource(R.string.status_error)
                }
                Text(status, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                when (item.status) {
                    ItemStatus.CONVERTING -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    ItemStatus.DONE -> Text("✓", color = colors.primary, fontWeight = FontWeight.Bold)
                    ItemStatus.ERROR -> Text("!", color = colors.error, fontWeight = FontWeight.Bold)
                    ItemStatus.WAITING -> Unit
                }
            }
        }
    }
}
