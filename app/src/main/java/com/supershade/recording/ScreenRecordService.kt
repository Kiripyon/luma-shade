package com.supershade.recording

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.view.WindowManager
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.supershade.R
import com.supershade.settings.ShadeSettings
import com.supershade.shizuku.StatusBarGovernor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.android.ext.android.inject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Luma's own screen recorder (Android's built-in one can only be started from its own Quick
 * Settings). Uses the public MediaProjection API: the user consents each time, and Android
 * shows its own recording indicator. Saves an MP4 to Movies/Luma Shade.
 */
class ScreenRecordService : Service() {

    private val settings: ShadeSettings by inject()
    private val governor: StatusBarGovernor by inject()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var recorder: MediaRecorder? = null
    private var output: ParcelFileDescriptor? = null
    private var outputUri: Uri? = null
    private var startedAtMs = 0L
    /** Previous `show_touches` value to put back, or null if we didn't change it. */
    private var previousShowTouches: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> { stopRecording(); return START_NOT_STICKY }
            ACTION_START -> {
                if (_isRecording.value) return START_NOT_STICKY
                val code = intent.getIntExtra(EXTRA_CODE, 0)
                val data = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(EXTRA_DATA, Intent::class.java)
                    else @Suppress("DEPRECATION") intent.getParcelableExtra(EXTRA_DATA)
                val audio = intent.getBooleanExtra(EXTRA_AUDIO, false)
                if (data == null) { stopSelf(); return START_NOT_STICKY }
                startRecording(code, data, audio)
            }
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startRecording(code: Int, data: Intent, audio: Boolean) {
        ensureChannel()
        // Android 14+: the media-projection service must be in the foreground before the
        // projection is created.
        var type = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
        if (audio) type = type or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        try {
            ServiceCompat.startForeground(this, NOTIF_ID, recordingNotification(), type)
        } catch (e: Exception) {
            fail("Couldn't start recording"); return
        }

        try {
            val mpm = getSystemService(MediaProjectionManager::class.java)
            val proj = mpm.getMediaProjection(code, data) ?: run { fail("Screen capture was not allowed"); return }
            projection = proj
            proj.registerCallback(object : MediaProjection.Callback() {
                // Android ended the capture (e.g. the user tapped Stop in the system chip).
                override fun onStop() { stopRecording() }
            }, Handler(Looper.getMainLooper()))

            val (w, h, dpi) = captureSize()
            val fps = frameRate()
            val uri = createOutput() ?: run { fail("Couldn't create the video file"); return }
            outputUri = uri
            val pfd = contentResolver.openFileDescriptor(uri, "rw") ?: run { fail("Couldn't open the video file"); return }
            output = pfd

            val rec = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else @Suppress("DEPRECATION") MediaRecorder()
            if (audio) rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setOutputFile(pfd.fileDescriptor)
            rec.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            rec.setVideoSize(w, h)
            rec.setVideoFrameRate(fps)
            rec.setVideoEncodingBitRate((w.toLong() * h * fps / 8).coerceIn(4_000_000L, 20_000_000L).toInt())
            if (audio) {
                rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                rec.setAudioEncodingBitRate(128_000)
                rec.setAudioSamplingRate(44_100)
            }
            rec.prepare()
            recorder = rec
            virtualDisplay = proj.createVirtualDisplay(
                "LumaScreenRecord", w, h, dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                rec.surface, null, null,
            )
            rec.start()
            startedAtMs = System.currentTimeMillis()
            _isRecording.value = true
            onStateChanged?.invoke()
            scope.launch { applyShowTaps() }
        } catch (e: Exception) {
            fail("Recording failed to start")
        }
    }

    private fun stopRecording() {
        if (!_isRecording.value && recorder == null) { stopSelf(); return }
        val savedUri = outputUri
        var saved = false
        try {
            recorder?.stop()
            saved = true
        } catch (_: RuntimeException) {
            // stop() throws if no frames were captured (stopped immediately).
        }
        cleanup()
        val uri = savedUri
        if (uri != null) {
            if (saved) {
                if (Build.VERSION.SDK_INT >= 29) {
                    runCatching {
                        contentResolver.update(uri, ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }, null, null)
                    }
                }
                postSavedNotification(uri)
            } else {
                runCatching { contentResolver.delete(uri, null, null) }
            }
        }
        _isRecording.value = false
        onStateChanged?.invoke()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun cleanup() {
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        recorder = null
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { projection?.stop() }
        projection = null
        runCatching { output?.close() }
        output = null
        outputUri = null
        restoreShowTaps()
    }

    private fun fail(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        val uri = outputUri
        cleanup()
        if (uri != null) runCatching { contentResolver.delete(uri, null, null) }
        _isRecording.value = false
        onStateChanged?.invoke()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    // ── Show taps (Android's developer option, switched through Shizuku for the recording) ──

    private suspend fun applyShowTaps() {
        val wanted = runCatching { settings.showTapsWhileRecording.first() }.getOrDefault(false)
        if (!wanted || !governor.canRunPrivileged) return
        val before = governor.runShellOutput("settings", "get", "system", "show_touches").trim()
        if (before == "1") return
        if (governor.runShell("settings", "put", "system", "show_touches", "1")) {
            previousShowTouches = if (before == "null" || before.isEmpty()) "0" else before
        }
    }

    private fun restoreShowTaps() {
        val previous = previousShowTouches ?: return
        previousShowTouches = null
        // Runs during teardown; keep it short and off the main thread's critical path.
        runBlocking(Dispatchers.IO) {
            withTimeoutOrNull(2000) { governor.runShell("settings", "put", "system", "show_touches", previous) }
        }
    }

    // ── Capture setup ──

    private fun captureSize(): Triple<Int, Int, Int> {
        val wm = getSystemService(WindowManager::class.java)
        val metrics = resources.displayMetrics
        var w: Int
        var h: Int
        if (Build.VERSION.SDK_INT >= 30) {
            val b = wm.maximumWindowMetrics.bounds
            w = b.width(); h = b.height()
        } else {
            w = metrics.widthPixels; h = metrics.heightPixels
        }
        // Keep the long side within what phone H.264 encoders reliably take.
        val longSide = maxOf(w, h)
        if (longSide > 2400) {
            val s = 2400f / longSide
            w = (w * s).roundToInt(); h = (h * s).roundToInt()
        }
        // Encoders need even dimensions.
        w -= w % 2; h -= h % 2
        return Triple(w, h, metrics.densityDpi)
    }

    private fun frameRate(): Int {
        val rate = runCatching {
            getSystemService(DisplayManager::class.java).getDisplay(android.view.Display.DEFAULT_DISPLAY).refreshRate
        }.getOrDefault(60f)
        return rate.roundToInt().coerceIn(30, 60)
    }

    private fun createOutput(): Uri? {
        val name = "Luma_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".mp4"
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, name)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= 29) {
                put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/Luma Shade")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        return runCatching {
            contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
        }.getOrNull()
    }

    // ── Notifications ──

    private fun ensureChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Screen recording", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Shown while Luma Shade is recording the screen"
                    setShowBadge(false)
                },
            )
        }
    }

    private fun recordingNotification(): Notification {
        val stop = PendingIntent.getService(
            this, 1,
            Intent(this, ScreenRecordService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_shade)
            .setContentTitle("Recording screen")
            .setContentText("Tap Stop to finish")
            .setOngoing(true)
            .setUsesChronometer(true)
            .setWhen(System.currentTimeMillis())
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(0, "Stop", stop)
            .setContentIntent(stop)
            .build()
    }

    private fun postSavedNotification(uri: Uri) {
        val view = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "video/mp4")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        val open = PendingIntent.getActivity(this, 2, view, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val seconds = ((System.currentTimeMillis() - startedAtMs) / 1000).coerceAtLeast(0)
        val n = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_shade)
            .setContentTitle("Screen recording saved")
            .setContentText("%d:%02d · Movies/Luma Shade · Tap to watch".format(seconds / 60, seconds % 60))
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        runCatching { getSystemService(NotificationManager::class.java).notify(SAVED_NOTIF_ID, n) }
    }

    override fun onDestroy() {
        if (recorder != null) stopRecording()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val ACTION_START = "com.lumashade.personal.screenrecord.START"
        private const val ACTION_STOP = "com.lumashade.personal.screenrecord.STOP"
        private const val EXTRA_CODE = "code"
        private const val EXTRA_DATA = "data"
        private const val EXTRA_AUDIO = "audio"
        private const val CHANNEL_ID = "luma_screen_record"
        private const val NOTIF_ID = 4710
        private const val SAVED_NOTIF_ID = 4711

        private val _isRecording = MutableStateFlow(false)
        val isRecording: StateFlow<Boolean> = _isRecording

        /** Lets the tile list refresh when recording starts or stops. */
        @Volatile var onStateChanged: (() -> Unit)? = null

        fun start(ctx: Context, code: Int, data: Intent, audio: Boolean) {
            val i = Intent(ctx, ScreenRecordService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_CODE, code)
                .putExtra(EXTRA_DATA, data)
                .putExtra(EXTRA_AUDIO, audio)
            ctx.startForegroundService(i)
        }

        fun stop(ctx: Context) {
            ctx.startService(Intent(ctx, ScreenRecordService::class.java).setAction(ACTION_STOP))
        }
    }
}
