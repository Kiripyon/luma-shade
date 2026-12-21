package com.supershade.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.supershade.domain.notification.DismissedHistoryCodec
import com.supershade.settings.ShadeSettings
import com.supershade.viewmodel.ShadeViewModel
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * Settings → Notifications: keep the dismissed-notifications list after a restart. Off by default,
 * because the list holds notification text. Stored only in Luma's private storage, never in
 * backups or diagnostics; notifications with one-time codes are never saved.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HistorySettingsCard(
    settings: ShadeSettings = koinInject(),
    viewModel: ShadeViewModel = koinInject(),
) {
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val on by settings.historyPersist.collectAsState(initial = false)
    val days by settings.historyRetentionDays.collectAsState(initial = 3)
    var cleared by remember { mutableStateOf(false) }

    Surface(shape = RoundedCornerShape(26.dp), color = scheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { scope.launch { settings.setHistoryPersist(!on) } },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Remember dismissed notifications",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        "Keeps the history list after a restart. Saved only on this phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                Switch(checked = on, onCheckedChange = { scope.launch { settings.setHistoryPersist(it) } })
            }
            if (on) {
                Text("Keep for", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DismissedHistoryCodec.RETENTION_OPTIONS.forEach { d ->
                        FilterChip(
                            selected = days == d,
                            onClick = { scope.launch { settings.setHistoryRetentionDays(d) } },
                            label = { Text(if (d == 1) "1 day" else "$d days") },
                        )
                    }
                }
                Text(
                    "Notifications that contain a one-time code are never saved.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = { viewModel.clearDismissedHistory(); cleared = true }) {
                    Text(if (cleared) "History cleared" else "Clear history now")
                }
            }
        }
    }
}
