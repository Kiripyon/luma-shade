package com.supershade.ui.shade

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.supershade.util.clockText
import kotlinx.coroutines.delay

/** The ticking time of a timer or stopwatch card, or null when there is none. */
@Composable
internal fun rememberLiveClock(base: Long?, countDown: Boolean): String? {
    val text by produceState<String?>(base?.let { clockText(it, countDown, System.currentTimeMillis()) }, base, countDown) {
        if (base == null) {
            value = null
            return@produceState
        }
        while (true) {
            value = clockText(base, countDown, System.currentTimeMillis())
            delay(1000L - (android.os.SystemClock.uptimeMillis() % 1000L))
        }
    }
    return text
}
