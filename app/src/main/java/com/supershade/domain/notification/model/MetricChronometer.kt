package com.supershade.domain.notification.model

/**
 * Android 17 MetricStyle timers (Google Clock) have no text and no chronometer extra: the time is
 * in "android.metrics". Read from the bundles so it builds without the API 37 SDK. A paused
 * timer has no zero time and gives null.
 */
internal data class MetricClock(val base: Long, val countDown: Boolean)

internal fun metricClock(extras: android.os.Bundle): MetricClock? = runCatching {
    @Suppress("DEPRECATION")
    val metrics = extras.get("android.metrics") as? java.util.ArrayList<*> ?: return null
    metrics.filterIsInstance<android.os.Bundle>().firstNotNullOfOrNull { metric ->
        val value = metric.getBundle("value") ?: metric
        val zero = value.getLong("zeroElapsedRealtime", 0L)
        if (zero <= 0L) null else MetricClock(
            // Elapsed-realtime clock to wall clock, which is what the cards count against.
            base = System.currentTimeMillis() - android.os.SystemClock.elapsedRealtime() + zero,
            countDown = value.getBoolean("countDown", false),
        )
    }
}.getOrNull()
