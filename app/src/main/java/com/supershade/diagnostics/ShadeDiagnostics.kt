package com.supershade.diagnostics

import android.app.ActivityManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Debug
import android.os.SystemClock
import android.view.Choreographer
import android.view.Display
import android.view.View
import android.view.ViewTreeObserver
import com.supershade.settings.MotionProfile
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Opt-in, in-memory performance recorder for the shade.
 *
 * Disabled by default: every hook is a single volatile-boolean check when not recording.
 * While recording it keeps bounded ring buffers only (no disk I/O until export) and
 * per-frame callbacks run only while the shade window is visible.
 *
 * Privacy: records timings, counts, enum names, display configuration and build info.
 * It never reads notification titles/text, package names of other apps, account data or
 * tokens. The exported report is built only from the fields below.
 *
 * Measurement labels in the report:
 *  - MEASURED (app): timestamps taken in this process on the UI thread.
 *  - MEASURED (system): numbers produced by Android (dumpsys gfxinfo / FrameTimeline),
 *    only available when Shizuku is connected.
 *  - ESTIMATE: derived values (e.g. missed deadlines from vsync and submit timestamps).
 *  Physical touch-to-display latency is NOT measured (no sensor or scan-out timestamps).
 */
object ShadeDiagnostics {

    @Volatile
    var isRecording: Boolean = false
        private set

    private const val MAX_EVENTS = 4000
    private const val MAX_FRAMES = 30000

    private var startUptimeMs = 0L
    private var startWallMs = 0L
    private val events = ArrayDeque<String>()
    private var droppedEvents = 0

    // Frame records (nanoseconds, CLOCK_MONOTONIC). Parallel arrays: no per-frame allocation.
    private val frameVsync = LongArray(MAX_FRAMES)
    private val frameSubmit = LongArray(MAX_FRAMES)
    private val framePeriod = LongArray(MAX_FRAMES)
    private val frameMoving = BooleanArray(MAX_FRAMES)
    private var frameCount = 0

    // Gesture latency samples (ms)
    private val recognition = ArrayList<Float>()      // ACTION_DOWN -> drag recognised
    private val inputToSubmit = ArrayList<Float>()    // drag-start event -> first frame submitted
    private val showToSubmit = ArrayList<Float>()     // window made visible -> first frame submitted
    private val dismissToHidden = ArrayList<Float>()  // dismiss requested -> window hidden

    private var pendingDragEventUptimeMs = -1L
    private var pendingShowNanos = -1L
    private var pendingDismissNanos = -1L

    private var memoryStart = ""
    private var profileText = ""
    private var systemGfxStart: String? = null
    /** When the current recording began; survives leaving and reopening the settings page. */
    val recordingStartedAt: Long get() = startWallMs

    var lastReport: String? = null
        private set

    /** True while the shade is mid-gesture or animating; set by the motion controller. */
    @Volatile var motionActive = false

    // ------------------------------------------------------------------ lifecycle

    @Synchronized
    fun start(context: Context, profile: MotionProfile) {
        events.clear(); droppedEvents = 0; frameCount = 0
        recognition.clear(); inputToSubmit.clear(); showToSubmit.clear(); dismissToHidden.clear()
        pendingDragEventUptimeMs = -1L; pendingShowNanos = -1L; pendingDismissNanos = -1L
        startUptimeMs = SystemClock.uptimeMillis()
        startWallMs = System.currentTimeMillis()
        memoryStart = memorySnapshot(context)
        profileText = describe(profile)
        isRecording = true
        event("recording", "started")
        // Re-read what's already in the shade so the report covers notifications that arrived
        // before recording (e.g. how a chat notification's names relate). No pop-ups: none are new.
        runCatching { com.supershade.service.NotificationCollector.instance?.refreshNotifications() }
    }

    /** Optional system-side baseline (e.g. gfxinfo reset via Shizuku) captured at start. */
    fun setSystemBaseline(text: String?) { systemGfxStart = text }

    @Synchronized
    fun stop(context: Context, systemGfx: String?): String {
        event("recording", "stopped")
        isRecording = false
        val report = buildReport(context, systemGfx)
        lastReport = report
        return report
    }

    // ------------------------------------------------------------------ hooks

    /** Current state of the gesture-capture windows. Kept even when not recording: no personal data. */
    private val status = java.util.concurrent.ConcurrentHashMap<String, String>()

    fun setStatus(key: String, value: String) { status[key] = value }

    fun event(type: String, detail: String = "") {
        if (!isRecording) return
        synchronized(this) {
            if (events.size >= MAX_EVENTS) { events.removeFirst(); droppedEvents++ }
            val t = SystemClock.uptimeMillis() - startUptimeMs
            events.addLast("+${t}ms $type${if (detail.isNotEmpty()) " $detail" else ""}")
        }
    }

    fun onGestureRecognised(downEventUptimeMs: Long, dragEventUptimeMs: Long) {
        if (!isRecording) return
        synchronized(this) { recognition.add((dragEventUptimeMs - downEventUptimeMs).toFloat()) }
        pendingDragEventUptimeMs = dragEventUptimeMs
    }

    fun onWindowShown() {
        if (!isRecording) return
        pendingShowNanos = System.nanoTime()
        event("overlay", "visible")
    }

    fun onDismissRequested(reason: String) {
        if (!isRecording) return
        pendingDismissNanos = System.nanoTime()
        event("dismiss", reason)
    }

    fun onWindowHidden() {
        if (!isRecording) return
        if (pendingDismissNanos > 0) {
            synchronized(this) { dismissToHidden.add((System.nanoTime() - pendingDismissNanos) / 1e6f) }
            pendingDismissNanos = -1L
        }
        event("overlay", "hidden")
    }

    // ------------------------------------------------------------------ frames

    /**
     * Attaches per-frame tracking to the overlay view while it is visible and a recording
     * is running. Returns a detach function. Uses a Choreographer callback for the vsync
     * timestamp and ViewTreeObserver frame-commit callbacks (API 29+) for the time the
     * frame was handed to the compositor.
     */
    fun trackFrames(view: View, refreshPeriodNanos: () -> Long): () -> Unit {
        if (!isRecording) return {}
        var lastVsync = 0L
        var active = true
        val choreographer = Choreographer.getInstance()
        val frameCallback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (!active || !isRecording) return
                lastVsync = frameTimeNanos
                choreographer.postFrameCallback(this)
            }
        }
        val drawListener = ViewTreeObserver.OnDrawListener {
            if (!active || !isRecording) return@OnDrawListener
            val vsync = lastVsync
            val moving = motionActive
            if (vsync == 0L) return@OnDrawListener
            view.viewTreeObserver.registerFrameCommitCallback {
                recordFrame(vsync, System.nanoTime(), refreshPeriodNanos(), moving)
            }
        }
        choreographer.postFrameCallback(frameCallback)
        view.viewTreeObserver.addOnDrawListener(drawListener)
        return {
            active = false
            choreographer.removeFrameCallback(frameCallback)
            try { view.viewTreeObserver.removeOnDrawListener(drawListener) } catch (_: Exception) {}
        }
    }

    private fun recordFrame(vsync: Long, submit: Long, period: Long, moving: Boolean) {
        if (!isRecording) return
        synchronized(this) {
            if (frameCount < MAX_FRAMES) {
                frameVsync[frameCount] = vsync
                frameSubmit[frameCount] = submit
                framePeriod[frameCount] = period
                frameMoving[frameCount] = moving
                frameCount++
            }
            if (pendingDragEventUptimeMs > 0) {
                // uptimeMillis and System.nanoTime share CLOCK_MONOTONIC.
                inputToSubmit.add(submit / 1e6f - pendingDragEventUptimeMs)
                pendingDragEventUptimeMs = -1L
            }
            if (pendingShowNanos > 0) {
                showToSubmit.add((submit - pendingShowNanos) / 1e6f)
                pendingShowNanos = -1L
            }
        }
    }

    // ------------------------------------------------------------------ report

    private fun pct(sorted: List<Float>, p: Double): Float =
        if (sorted.isEmpty()) Float.NaN else sorted[((sorted.size - 1) * p).roundToInt()]

    private fun summary(values: List<Float>): String {
        if (values.isEmpty()) return "n=0"
        val s = values.sorted()
        return String.format(
            Locale.US, "n=%d median=%.1f p90=%.1f p95=%.1f p99=%.1f max=%.1f",
            s.size, pct(s, .5), pct(s, .9), pct(s, .95), pct(s, .99), s.last(),
        )
    }

    private fun buildReport(context: Context, systemGfx: String?): String = buildString {
        val durationS = (SystemClock.uptimeMillis() - startUptimeMs) / 1000f
        appendLine("# Luma Shade performance report")
        appendLine("format=1")
        appendLine("app_version=${versionName(context)}")
        appendLine("device=${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine("android=${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine(String.format(Locale.US, "recording_seconds=%.1f", durationS))
        appendLine("motion_profile=$profileText")
        appendLine()

        appendLine("## Gesture capture status [MEASURED (app)]")
        val a11yRunning = com.supershade.service.SuperShadeAccessibilityService.isRunning()
        appendLine("a11y_service_running=$a11yRunning")
        val enabledList = try {
            android.provider.Settings.Secure.getString(context.contentResolver,
                android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        } catch (_: Throwable) { "" }
        appendLine("a11y_service_enabled_in_settings=${enabledList.contains(context.packageName)}")
        if (status.isEmpty()) appendLine("(no gesture windows reported)")
        status.toSortedMap().forEach { (k, v) -> appendLine("$k=$v") }
        appendLine()

        appendLine("## Display / foldable configuration [MEASURED (app)]")
        append(displaySnapshot(context))
        appendLine()

        appendLine("## Frames [vsync -> frame submitted to compositor; MEASURED (app) timestamps]")
        appendLine("note: excludes GPU completion and display scan-out; deadline = one refresh period after vsync")
        synchronized(this) {
            for ((label, filter) in listOf("all_frames" to null, "frames_during_motion" to true, "frames_static" to false)) {
                val durations = ArrayList<Float>()
                var missed = 0
                var skippedVsyncs = 0L
                var prevVsync = 0L
                var prevPeriod = 0L
                for (i in 0 until frameCount) {
                    if (filter != null && frameMoving[i] != filter) continue
                    val d = frameSubmit[i] - frameVsync[i]
                    durations.add(d / 1e6f)
                    if (d > framePeriod[i]) missed++
                    if (filter == true && prevVsync > 0 && prevPeriod > 0) {
                        val gap = frameVsync[i] - prevVsync
                        if (gap < 250_000_000L) skippedVsyncs += ((gap - prevPeriod / 2) / prevPeriod - 1).coerceAtLeast(0)
                    }
                    prevVsync = frameVsync[i]; prevPeriod = framePeriod[i]
                }
                appendLine("$label: ${summary(durations)} (ms)")
                if (durations.isNotEmpty()) {
                    appendLine(String.format(Locale.US, "$label missed_deadline_estimate=%d (%.1f%%) [ESTIMATE]",
                        missed, 100f * missed / durations.size))
                }
                if (filter == true) appendLine("frames_during_motion skipped_vsyncs_estimate=$skippedVsyncs [ESTIMATE]")
            }
            appendLine("frames_recorded=$frameCount (cap $MAX_FRAMES)")
            appendLine()
            appendLine("## Gesture & overlay latency [MEASURED (app), ms]")
            appendLine("touch_down_to_drag_recognised: ${summary(recognition)}")
            appendLine("drag_input_event_to_first_frame_submitted: ${summary(inputToSubmit)}")
            appendLine("overlay_visible_to_first_frame_submitted: ${summary(showToSubmit)}")
            appendLine("dismiss_request_to_overlay_hidden: ${summary(dismissToHidden)}")
            appendLine("note: input event times are kernel timestamps of the touch event; touch-sensor and display latency are not included")
        }
        appendLine()

        appendLine("## Memory [MEASURED (app)]")
        appendLine("at_start: $memoryStart")
        appendLine("at_stop: ${memorySnapshot(context)}")
        appendLine()

        appendLine("## System frame metrics [MEASURED (system): dumpsys gfxinfo via Shizuku]")
        if (systemGfx.isNullOrBlank()) {
            appendLine("unavailable (Shizuku not connected)")
        } else {
            append(systemGfx)
        }
        appendLine()

        appendLine("## Events (overlay lifecycle, dismissal sources, refresh rate, errors)")
        synchronized(this) {
            if (droppedEvents > 0) appendLine("(oldest $droppedEvents events dropped)")
            events.forEach { appendLine(it) }
        }
    }

    // ------------------------------------------------------------------ snapshots

    fun describe(p: MotionProfile): String =
        "preset=${p.preset.id} customised=${p.isCustomised} duration=${p.durationScale} blur=${p.blurIntensity} " +
            "preload=${p.preloadOverlay} high_refresh=${p.preferHighRefresh} reduced_motion=${p.reducedMotion}"

    fun displaySnapshot(context: Context): String = buildString {
        val dm = context.getSystemService(DisplayManager::class.java)
        val cfg = context.resources.configuration
        appendLine("config: ${cfg.screenWidthDp}x${cfg.screenHeightDp}dp sw=${cfg.smallestScreenWidthDp}dp density=${context.resources.displayMetrics.densityDpi} orientation=${cfg.orientation}")
        dm?.displays?.forEach { d ->
            val mode = d.mode
            val rates = d.supportedModes
                .filter { it.physicalWidth == mode.physicalWidth && it.physicalHeight == mode.physicalHeight }
                .map { it.refreshRate.roundToInt() }.distinct().sorted()
            appendLine("display ${d.displayId}: ${mode.physicalWidth}x${mode.physicalHeight} current=${d.refreshRate.roundToInt()}Hz available=$rates state=${d.state} rotation=${d.rotation}")
        }
    }

    fun currentRefreshRate(context: Context): Float = try {
        context.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate ?: 60f
    } catch (_: Throwable) { 60f }

    private fun memorySnapshot(context: Context): String = try {
        val mi = Debug.MemoryInfo()
        Debug.getMemoryInfo(mi)
        val rt = Runtime.getRuntime()
        val am = context.getSystemService(ActivityManager::class.java)
        String.format(
            Locale.US, "pss=%.1fMB java_heap_used=%.1fMB native_heap=%.1fMB low_ram_device=%s",
            mi.totalPss / 1024f, (rt.totalMemory() - rt.freeMemory()) / 1048576f,
            Debug.getNativeHeapAllocatedSize() / 1048576f, am?.isLowRamDevice,
        )
    } catch (e: Exception) { "unavailable (${e.javaClass.simpleName})" }

    private fun versionName(context: Context): String = try {
        val pi = context.packageManager.getPackageInfo(context.packageName, 0)
        "${pi.versionName} (${if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode else 0})"
    } catch (_: Exception) { "?" }

    /** Keeps only aggregate lines from `dumpsys gfxinfo` (no window titles or view data). */
    fun sanitiseGfxInfo(raw: String): String = raw.lineSequence()
        .map { it.trim() }
        .filter { line ->
            listOf(
                "Total frames rendered", "Janky frames", "50th percentile", "90th percentile",
                "95th percentile", "99th percentile", "Number Missed Vsync", "Number High input latency",
                "Number Slow UI thread", "Number Slow bitmap uploads", "Number Slow issue draw commands",
                "Number Frame deadline missed", "50th gpu percentile", "90th gpu percentile",
                "95th gpu percentile", "99th gpu percentile", "Stats since",
            ).any { line.startsWith(it) }
        }
        .joinToString("\n", postfix = "\n")
}
