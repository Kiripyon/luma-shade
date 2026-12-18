package com.supershade.ui.shade

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Calendar

/**
 * The next alarm the user set ("7:00 am", or "Sat 7:00 am" when it's more than a day away),
 * from AlarmManager.getNextAlarmClock(): no permission needed. Null when none within a week.
 */
internal fun nextAlarmLabel(context: Context, now: Long = System.currentTimeMillis()): String? {
    val am = context.getSystemService(AlarmManager::class.java) ?: return null
    val at = am.nextAlarmClock?.triggerTime ?: return null
    if (at <= now || at - now > 7 * 24 * 60 * 60_000L) return null
    val is24 = android.text.format.DateFormat.is24HourFormat(context)
    val time = android.text.format.DateFormat.format(if (is24) "HH:mm" else "h:mm a", at).toString()
        .lowercase()
    return if (at - now < 24 * 60 * 60_000L) time
    else android.text.format.DateFormat.format("EEE", Calendar.getInstance().apply { timeInMillis = at }).toString() + " " + time
}

/** Small "⏰ 7:00 am" chip for the shade header; tapping opens the Clock app's alarms. */
@Composable
internal fun NextAlarmChip(color: Color, modifier: Modifier = Modifier, fontSize: Int = 14) {
    val context = LocalContext.current
    // Re-checked every minute while the shade is around; changing an alarm shows up within it.
    val label by produceState(nextAlarmLabel(context)) {
        while (true) {
            value = nextAlarmLabel(context)
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }
    val text = label ?: return
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .clickable {
                runCatching {
                    context.startActivity(
                        Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            }
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Alarm, contentDescription = "Next alarm", tint = color, modifier = Modifier.size((fontSize + 1).dp))
        Spacer(Modifier.width(4.dp))
        Text(text, color = color, style = TextStyle(fontSize = fontSize.sp, fontWeight = FontWeight.Medium), maxLines = 1)
    }
}
