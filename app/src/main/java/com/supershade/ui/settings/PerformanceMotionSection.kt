package com.supershade.ui.settings

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.supershade.settings.MotionPreset
import com.supershade.settings.MotionProfile
import com.supershade.settings.ShadeSettings
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import kotlin.math.roundToInt

/**
 * Settings → Performance & Motion. Presets fill in every value; changing an individual
 * value marks the profile as customised until a preset is chosen again.
 */
@Composable
fun PerformanceMotionSection(
    settings: ShadeSettings = koinInject(),
    haptics: com.supershade.haptics.SuperHaptics = koinInject(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profile by settings.motionProfile.collectAsState(initial = MotionProfile.defaultsFor(MotionPreset.BALANCED))
    val blurSupported = remember { isCrossWindowBlurSupported(context) }
    val maxRefresh = remember { maxRefreshRate(context) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "PERFORMANCE & MOTION",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = if (profile.isCustomised) "${profile.preset.label} • Custom" else profile.preset.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Presets
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MotionPreset.entries.forEach { preset ->
                        val selected = profile.preset == preset
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                if (selected) 2.dp else 1.dp,
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { scope.launch { settings.setMotionPreset(preset) } },
                        ) {
                            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = preset.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Animation duration
                var duration by remember(profile.durationScale) { mutableFloatStateOf(profile.durationScale) }
                SliderSetting(
                    title = "Animation duration",
                    valueLabel = "${(duration * 100).roundToInt()}%",
                    description = "How long the shade takes to settle after you let go. Dragging always follows your finger.",
                    value = duration,
                    range = MotionProfile.MIN_DURATION_SCALE..MotionProfile.MAX_DURATION_SCALE,
                    onChange = { duration = it },
                    onChangeFinished = { scope.launch { settings.setMotionDurationScale(duration) } },
                )

                // Blur
                var blur by remember(profile.blurIntensity) { mutableFloatStateOf(profile.blurIntensity) }
                SliderSetting(
                    title = "Background blur",
                    valueLabel = if (blur <= 0.01f) "Off" else "${(blur * 100).roundToInt()}%",
                    description = if (blurSupported) {
                        "Hardware window blur behind the shade. Off uses a tinted translucent background instead."
                    } else {
                        "Window blur is unavailable right now (unsupported, or turned off by battery saver), so a tinted background is used."
                    },
                    value = blur,
                    range = 0f..1f,
                    enabled = blurSupported,
                    onChange = { blur = it },
                    onChangeFinished = { scope.launch { settings.setMotionBlurIntensity(blur) } },
                )

                SwitchSetting(
                    title = "Keep shade preloaded",
                    description = "Keeps the shade's window ready while hidden so it opens without a cold start. Uses some memory; no work runs while hidden.",
                    checked = profile.preloadOverlay,
                    onChange = { scope.launch { settings.setMotionPreloadOverlay(it) } },
                )

                if (maxRefresh > 61f) {
                    SwitchSetting(
                        title = "Prefer high refresh rate",
                        description = "Requests up to ${maxRefresh.roundToInt()} Hz while the shade is on screen. Never applied while it is hidden.",
                        checked = profile.preferHighRefresh,
                        onChange = { scope.launch { settings.setMotionPreferHighRefresh(it) } },
                    )
                }

                val hapticsOn by settings.hapticsEnabled.collectAsState(initial = true)
                SwitchSetting(
                    title = "Haptic feedback",
                    description = "Subtle system haptics for toggles, sliders, long presses and expand/collapse. Follows Android's touch-feedback setting.",
                    checked = hapticsOn,
                    onChange = { on ->
                        scope.launch { settings.setHapticsEnabled(on) }
                        haptics.enabled = on
                    },
                )

                SwitchSetting(
                    title = "Reduced motion",
                    description = "Short fades instead of slides, and no overshoot.",
                    checked = profile.reducedMotion,
                    onChange = { scope.launch { settings.setMotionReducedMotion(it) } },
                )

                if (profile.isCustomised) {
                    TextButton(onClick = { scope.launch { settings.setMotionPreset(profile.preset) } }) {
                        Text("Reset to ${profile.preset.label} defaults")
                    }
                }
            }
        }
    }
}

@Composable
private fun SliderSetting(
    title: String,
    valueLabel: String,
    description: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    onChangeFinished: () -> Unit,
    enabled: Boolean = true,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(valueLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Slider(
            value = value,
            onValueChange = onChange,
            onValueChangeFinished = onChangeFinished,
            valueRange = range,
            enabled = enabled,
        )
    }
}

@Composable
private fun SwitchSetting(
    title: String,
    description: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private fun isCrossWindowBlurSupported(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        (context.getSystemService(WindowManager::class.java)?.isCrossWindowBlurEnabled == true)

private fun maxRefreshRate(context: Context): Float = try {
    context.getSystemService(DisplayManager::class.java)
        ?.getDisplay(Display.DEFAULT_DISPLAY)
        ?.supportedModes?.maxOfOrNull { it.refreshRate } ?: 60f
} catch (_: Throwable) { 60f }
