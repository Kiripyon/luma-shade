package com.supershade.ui.shade

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** One battery reading from an earbuds-style notification, e.g. "Left 96%". */
internal data class BatteryPart(val label: String, val percent: Int)

private val batteryRegex = Regex("""\b(left|right|case|l|r)\b\s*:?\s*(\d{1,3})\s*%""", RegexOption.IGNORE_CASE)

/**
 * Reads "Left 96% Case 85% Right 94%" (and "L 90% R 88%", "Case: 40%") into parts, ordered
 * Left, Case, Right as on the buds themselves. Needs at least two readings, so a single
 * percentage (a download, a battery saver note) never matches.
 */
internal fun parseDeviceBattery(text: String): List<BatteryPart>? {
    if (text.length > 120) return null
    val parts = batteryRegex.findAll(text).mapNotNull { m ->
        val pct = m.groupValues[2].toIntOrNull()?.takeIf { it in 0..100 } ?: return@mapNotNull null
        val label = when (m.groupValues[1].lowercase()) {
            "l", "left" -> "Left"
            "r", "right" -> "Right"
            else -> "Case"
        }
        BatteryPart(label, pct)
    }.distinctBy { it.label }.toList()
    if (parts.size < 2) return null
    val order = listOf("Left", "Case", "Right")
    return parts.sortedBy { order.indexOf(it.label) }
}

private fun batteryColor(pct: Int): Color = when {
    pct <= 10 -> Color(0xFFFF453A)
    pct <= 20 -> Color(0xFFFF9F0A)
    else -> Color(0xFF30D158)
}

/**
 * Earbuds battery card (One UI / Glass): headphones icon, device name and time, then one
 * gauge per part. Replaces the plain "Left 96% Case 85% Right 94%" line.
 */
@Composable
internal fun DeviceBatteryRow(
    title: String,
    time: String,
    parts: List<BatteryPart>,
    glass: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val track = if (glass) Color.White.copy(alpha = 0.22f) else scheme.onSurface.copy(alpha = 0.12f)
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.size(50.dp).clip(CircleShape)
                .background(if (glass) Color.White.copy(alpha = 0.22f) else scheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.Headphones,
                contentDescription = null,
                tint = if (glass) Color.White else scheme.onPrimaryContainer,
                modifier = Modifier.size(26.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = time,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                    color = scheme.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().padding(end = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                parts.forEach { part ->
                    val fill by animateFloatAsState(part.percent / 100f, label = "battery")
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                part.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "${part.percent}%",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                                color = scheme.onSurface,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)).background(track)) {
                            Box(
                                Modifier.fillMaxWidth(fill).fillMaxHeight().clip(RoundedCornerShape(50))
                                    .background(batteryColor(part.percent)),
                            )
                        }
                    }
                }
            }
        }
    }
}
