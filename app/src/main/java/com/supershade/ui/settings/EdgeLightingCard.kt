package com.supershade.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.supershade.service.EdgeLightingMode
import com.supershade.service.EdgeLightingOverlay
import com.supershade.settings.ShadeSettings
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/** Settings → Now bar & pop-ups: edge lighting mode, with a button to see it. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun EdgeLightingCard(settings: ShadeSettings = koinInject()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mode by settings.edgeLighting.collectAsState(initial = EdgeLightingMode.OFF)
    val preview = remember(context) { EdgeLightingOverlay(context.applicationContext) }
    val scheme = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(26.dp), color = scheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Edge lighting", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    Text(
                        "${mode.description}. Follows quiet hours and app rules.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                FilledTonalButton(onClick = { preview.flash(context.packageName) }) { Text("Try it") }
            }
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                EdgeLightingMode.entries.forEachIndexed { i, m ->
                    SegmentedButton(
                        selected = mode == m,
                        onClick = { scope.launch { settings.setEdgeLighting(m) } },
                        shape = SegmentedButtonDefaults.itemShape(i, EdgeLightingMode.entries.size),
                        label = { Text(m.label, maxLines = 1) },
                    )
                }
            }
        }
    }
}

/** Settings → Now bar & pop-ups: the status-bar pill for live items. */
@Composable
internal fun NowPillCard(settings: ShadeSettings = koinInject()) {
    val scope = rememberCoroutineScope()
    val on by settings.nowPillEnabled.collectAsState(initial = true)
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = { scope.launch { settings.setNowPillEnabled(!on) } },
        shape = RoundedCornerShape(26.dp),
        color = scheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Show on the status bar", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                Text(
                    "A small pill at the top for calls, recordings, timers and navigation while the shade is closed. Tap it to open the shade.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            androidx.compose.material3.Switch(checked = on, onCheckedChange = { v -> scope.launch { settings.setNowPillEnabled(v) } })
        }
    }
}
