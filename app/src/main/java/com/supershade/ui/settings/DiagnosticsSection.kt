package com.supershade.ui.settings

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.supershade.diagnostics.DiagnosticsController
import com.supershade.diagnostics.ShadeDiagnostics
import com.supershade.settings.ShadeSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * Settings → Developer diagnostics. Off by default. Start a recording, use the shade
 * normally, then stop and export a sanitised report (no notification content).
 */
@Composable
fun DiagnosticsSection(
    settings: ShadeSettings = koinInject(),
    controller: DiagnosticsController = koinInject(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val enabled by settings.diagnosticsEnabled.collectAsState(initial = false)
    var recording by remember { mutableStateOf(ShadeDiagnostics.isRecording) }
    var report by remember { mutableStateOf(ShadeDiagnostics.lastReport) }
    var startedAt by remember { mutableLongStateOf(0L) }
    var elapsed by remember { mutableLongStateOf(0L) }

    LaunchedEffect(recording) {
        while (recording) {
            elapsed = (System.currentTimeMillis() - startedAt) / 1000
            delay(1000)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "DEVELOPER DIAGNOSTICS",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Performance recording", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        Text(
                            "Measures frame timing, gesture latency, overlay show/hide, refresh rate and memory while you use the shade. Reports contain no notification content.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = enabled, onCheckedChange = { on ->
                        scope.launch {
                            if (!on && ShadeDiagnostics.isRecording) { report = controller.stop(); recording = false }
                            settings.setDiagnosticsEnabled(on)
                        }
                    })
                }
                if (enabled) {
                    val engine by settings.shadeEngine.collectAsState(initial = com.supershade.engine.ShadeEngine.FULL_COMPOSE)
                    Text("Shade engine (experimental)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    Text(
                        "Prototypes A–C show a minimal shade (clock, six tiles, brightness, notifications) for comparing how each rendering approach feels. Takes effect the next time the shade opens.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    com.supershade.engine.ShadeEngine.entries.forEach { e ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable { scope.launch { settings.setShadeEngine(e) } },
                        ) {
                            androidx.compose.material3.RadioButton(selected = engine == e, onClick = { scope.launch { settings.setShadeEngine(e) } })
                            Text(e.label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (!recording) {
                        Button(onClick = {
                            scope.launch {
                                controller.start()
                                startedAt = System.currentTimeMillis()
                                recording = true
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Start recording") }
                        Text(
                            "Then open and close the shade the way you normally do (swipes, Home, Back, folding…), come back here and stop.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text("Recording… ${elapsed}s", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        Button(onClick = {
                            scope.launch {
                                report = controller.stop()
                                recording = false
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Stop recording") }
                    }
                    val r = report
                    if (r != null && !recording) {
                        Text(
                            "Last report: ${r.lines().size} lines",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = {
                                val path = controller.saveToDownloads(r)
                                Toast.makeText(context, path?.let { "Saved to $it" } ?: "Could not save", Toast.LENGTH_LONG).show()
                            }, modifier = Modifier.weight(1f)) { Text("Save to Downloads") }
                            OutlinedButton(onClick = {
                                context.startActivity(controller.shareIntent(r))
                            }, modifier = Modifier.weight(1f)) { Text("Share") }
                        }
                    }
                }
            }
        }
    }
}
