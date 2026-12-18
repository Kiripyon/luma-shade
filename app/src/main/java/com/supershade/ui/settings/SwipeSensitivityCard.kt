package com.supershade.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.supershade.settings.ShadeSettings
import com.supershade.ui.shade.SwipeSensitivity
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/** Settings → Gestures: how deliberate a swipe must be to dismiss a notification. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun SwipeSensitivityCard(settings: ShadeSettings = koinInject()) {
    val scope = rememberCoroutineScope()
    val current by settings.swipeSensitivity.collectAsState(initial = SwipeSensitivity.NORMAL)
    val scheme = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(26.dp), color = scheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.padding(horizontal = 4.dp)) {
                Text("Swipe to dismiss", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                Text(
                    "${current.description}. A shorter swipe shows Snooze.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SwipeSensitivity.entries.forEachIndexed { i, s ->
                    SegmentedButton(
                        selected = current == s,
                        onClick = { scope.launch { settings.setSwipeSensitivity(s) } },
                        shape = SegmentedButtonDefaults.itemShape(i, SwipeSensitivity.entries.size),
                        label = { Text(s.label, maxLines = 1) },
                    )
                }
            }
        }
    }
}
