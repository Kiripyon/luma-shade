package com.supershade.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.supershade.domain.rules.LayoutPresets
import com.supershade.settings.ShadeSettings
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * Settings → Appearance: save the current look and layout (theme, colours, tiles, density, backdrop,
 * motion of the panel) under a name, and switch back to it later. Notification rules, pop-ups,
 * quiet hours and permissions are not part of a preset.
 */
@Composable
internal fun LayoutPresetsCard(settings: ShadeSettings = koinInject()) {
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val presets by settings.layoutPresets.collectAsState(initial = emptyList())
    var name by remember { mutableStateOf("") }
    var applied by remember { mutableStateOf<String?>(null) }
    val replacing = presets.any { it.name.equals(LayoutPresets.cleanName(name), ignoreCase = true) }
    val full = presets.size >= LayoutPresets.MAX_PRESETS && !replacing
    val canSave = LayoutPresets.cleanName(name).isNotEmpty() && !full

    Surface(shape = RoundedCornerShape(26.dp), color = scheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Layout presets", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(
                "Save your theme, colours, tiles and density under a name and switch between them. " +
                    "Notification rules and permissions aren't included.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
            presets.forEach { preset ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        preset.name,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = {
                        scope.launch {
                            val ok = runCatching { settings.applyLayoutPreset(preset.name) }.getOrDefault(false)
                            applied = if (ok) preset.name else null
                        }
                    }) { Text(if (applied == preset.name) "Applied" else "Apply") }
                    IconButton(onClick = { scope.launch { settings.deleteLayoutPreset(preset.name) } }) {
                        Icon(Icons.Default.Close, contentDescription = "Delete preset ${preset.name}")
                    }
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(LayoutPresets.MAX_NAME) },
                singleLine = true,
                label = { Text("Preset name") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    val n = name
                    name = ""
                    scope.launch { settings.saveLayoutPreset(n) }
                },
                enabled = canSave,
            ) { Text(if (full) "Preset limit reached" else if (replacing) "Replace with current look" else "Save current look") }
        }
    }
}
