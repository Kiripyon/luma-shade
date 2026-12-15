package com.supershade.recording

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.view.Surface
import java.io.FileDescriptor
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** What sound goes into a recording. */
enum class RecordAudio(val id: String, val label: String) {
    NONE("none", "No sound"),
    PHONE("phone", "Phone sound"),
    MIC("mic", "Microphone"),
    BOTH("both", "Phone sound + microphone");

    val usesPhone get() = this == PHONE || this == BOTH
    val usesMic get() = this == MIC || this == BOTH

    companion object {
        fun fromId(id: String?) = entries.firstOrNull { it.id == id } ?: NONE
    }
}

/**
 * Screen + sound to MP4. The screen goes into an H.264 encoder through [inputSurface] (the
 * virtual display renders straight into it). Sound is "phone sound" via Android's playback
 * capture (what apps are playing; apps can opt out, and calls are never captured), the
 * microphone, or both mixed, encoded as AAC. Both streams meet in a [MediaMuxer].
 *
 * Timestamps for both streams come from System.nanoTime(), the clock the display's frames use.
 */
class ScreenEncoder(
    private val fd: FileDescriptor,
    private val width: Int,
    private val height: Int,
    private val fps: Int,
    private val videoBitRate: Int,
    private val audio: RecordAudio,
    private val projection: MediaProjection,
) {
    lateinit var inputSurface: Surface
        private set

    private lateinit var videoCodec: MediaCodec
    private var audioCodec: MediaCodec? = null
    private var phoneRecord: AudioRecord? = null
    private var micRecord: AudioRecord? = null
    private lateinit var muxer: MediaMuxer

    private val lock = Object()
    private var videoTrack = -1
    private var audioTrack = -1
    private var muxerStarted = false
    private var baseUs = -1L
    private var lastVideoUs = -1L
    private var lastAudioUs = -1L
    @Volatile private var videoSamples = 0

    @Volatile private var running = false
    private var videoThread: Thread? = null
    private var audioThread: Thread? = null

    /** Whether the audio could actually be set up (false = recording continues silently). */
    var audioActive = false
        private set

    @SuppressLint("MissingPermission") // RECORD_AUDIO is requested before any sound mode is used.
    fun prepare() {
        muxer = MediaMuxer(fd, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

        val vf = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, videoBitRate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            // Keep producing frames on a still screen so sound never waits for the picture.
            setLong(MediaFormat.KEY_REPEAT_PREVIOUS_FRAME_AFTER, 1_000_000L / 10)
        }
        videoCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        videoCodec.configure(vf, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        inputSurface = videoCodec.createInputSurface()

        if (audio != RecordAudio.NONE) {
            audioActive = runCatching { prepareAudio() }.getOrElse { releaseAudio(); false }
        }
    }

    @SuppressLint("MissingPermission")
    private fun prepareAudio(): Boolean {
        val minBuf = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT)
            .coerceAtLeast(FRAMES_PER_READ * 4) * 4
        if (audio.usesPhone) {
            val capture = AudioPlaybackCaptureConfiguration.Builder(projection)
                .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                .addMatchingUsage(AudioAttributes.USAGE_GAME)
                .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                .build()
            phoneRecord = AudioRecord.Builder()
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_IN_STEREO)
                        .build(),
                )
                .setBufferSizeInBytes(minBuf)
                .setAudioPlaybackCaptureConfig(capture)
                .build()
                .takeIf { it.state == AudioRecord.STATE_INITIALIZED }
        }
        if (audio.usesMic) {
            val micBuf = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
                .coerceAtLeast(FRAMES_PER_READ * 2) * 4
            micRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC, SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, micBuf,
            ).takeIf { it.state == AudioRecord.STATE_INITIALIZED }
        }
        if (phoneRecord == null && micRecord == null) return false

        val af = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, SAMPLE_RATE, 2).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 160_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, FRAMES_PER_READ * 4 * 2)
        }
        audioCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
            configure(af, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        }
        return true
    }

    fun start() {
        running = true
        videoCodec.start()
        videoThread = Thread({ drainVideo() }, "LumaRecVideo").apply { start() }
        val ac = audioCodec
        if (audioActive && ac != null) {
            ac.start()
            phoneRecord?.startRecording()
            micRecord?.startRecording()
            audioThread = Thread({ audioLoop(ac) }, "LumaRecAudio").apply { start() }
        }
    }

    /** Ends both streams and finishes the file. Returns false if no picture was recorded. */
    fun stop(): Boolean {
        running = false
        runCatching { videoCodec.signalEndOfInputStream() }
        runCatching { audioThread?.join(3000) }
        runCatching { videoThread?.join(3000) }
        val ok: Boolean
        synchronized(lock) {
            ok = muxerStarted && videoSamples > 0
            if (muxerStarted) runCatching { muxer.stop() }
            muxerStarted = false
        }
        release()
        return ok
    }

    fun release() {
        running = false
        runCatching { videoCodec.stop() }
        runCatching { videoCodec.release() }
        runCatching { inputSurface.release() }
        releaseAudio()
        runCatching { muxer.release() }
    }

    private fun releaseAudio() {
        runCatching { phoneRecord?.stop() }
        runCatching { phoneRecord?.release() }
        phoneRecord = null
        runCatching { micRecord?.stop() }
        runCatching { micRecord?.release() }
        micRecord = null
        runCatching { audioCodec?.stop() }
        runCatching { audioCodec?.release() }
        audioCodec = null
    }

    // ── Video ──

    private fun drainVideo() {
        val info = MediaCodec.BufferInfo()
        while (true) {
            val idx = try { videoCodec.dequeueOutputBuffer(info, 10_000) } catch (_: IllegalStateException) { return }
            when {
                idx == MediaCodec.INFO_TRY_AGAIN_LATER -> Unit // keep waiting until end of stream
                idx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> synchronized(lock) {
                    videoTrack = muxer.addTrack(videoCodec.outputFormat)
                    maybeStartMuxer()
                }
                idx >= 0 -> {
                    val buf = videoCodec.getOutputBuffer(idx)
                    if (buf != null && info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                        write(isVideo = true, buf, info)
                    }
                    videoCodec.releaseOutputBuffer(idx, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                }
            }
        }
    }

    // ── Audio ──

    private fun audioLoop(codec: MediaCodec) {
        val stereo = ShortArray(FRAMES_PER_READ * 2)
        val mic = ShortArray(FRAMES_PER_READ)
        val bytes = ByteBuffer.allocate(FRAMES_PER_READ * 4).order(ByteOrder.LITTLE_ENDIAN)
        val info = MediaCodec.BufferInfo()
        val phone = phoneRecord
        val micRec = micRecord
        while (running) {
            var frames: Int
            if (phone != null) {
                val n = phone.read(stereo, 0, stereo.size)
                if (n <= 0) { drainAudio(codec, info, false); continue }
                frames = n / 2
                if (micRec != null) {
                    val m = micRec.read(mic, 0, frames)
                    for (i in 0 until minOf(m.coerceAtLeast(0), frames)) {
                        val v = mic[i].toInt()
                        stereo[2 * i] = clip(stereo[2 * i] + v)
                        stereo[2 * i + 1] = clip(stereo[2 * i + 1] + v)
                    }
                }
            } else if (micRec != null) {
                val m = micRec.read(mic, 0, FRAMES_PER_READ)
                if (m <= 0) { drainAudio(codec, info, false); continue }
                frames = m
                for (i in 0 until m) { stereo[2 * i] = mic[i]; stereo[2 * i + 1] = mic[i] }
            } else return
            // The samples just read ended "now"; their first one was frames/rate earlier.
            val ptsUs = System.nanoTime() / 1000 - frames * 1_000_000L / SAMPLE_RATE
            bytes.clear()
            for (i in 0 until frames * 2) bytes.putShort(stereo[i])
            bytes.flip()
            queueAudio(codec, bytes, ptsUs, endOfStream = false)
            drainAudio(codec, info, false)
        }
        queueAudio(codec, ByteBuffer.allocate(0), System.nanoTime() / 1000, endOfStream = true)
        drainAudio(codec, info, true)
    }

    private fun clip(v: Int): Short = v.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()

    private fun queueAudio(codec: MediaCodec, data: ByteBuffer, ptsUs: Long, endOfStream: Boolean) {
        val idx = try { codec.dequeueInputBuffer(10_000) } catch (_: IllegalStateException) { return }
        if (idx < 0) return
        val input = codec.getInputBuffer(idx) ?: return
        input.clear()
        val size = minOf(data.remaining(), input.remaining())
        if (size > 0) {
            val slice = data.duplicate().apply { limit(position() + size) }
            input.put(slice)
        }
        codec.queueInputBuffer(idx, 0, size, ptsUs, if (endOfStream) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0)
    }

    private fun drainAudio(codec: MediaCodec, info: MediaCodec.BufferInfo, untilEnd: Boolean) {
        while (true) {
            val idx = try { codec.dequeueOutputBuffer(info, if (untilEnd) 10_000 else 0) } catch (_: IllegalStateException) { return }
            when {
                idx == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!untilEnd) return
                idx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> synchronized(lock) {
                    audioTrack = muxer.addTrack(codec.outputFormat)
                    maybeStartMuxer()
                }
                idx >= 0 -> {
                    val buf = codec.getOutputBuffer(idx)
                    if (buf != null && info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                        write(isVideo = false, buf, info)
                    }
                    codec.releaseOutputBuffer(idx, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                }
            }
        }
    }

    // ── Muxer ──

    private fun maybeStartMuxer() {
        if (muxerStarted || videoTrack < 0) return
        if (audioActive && audioTrack < 0) return
        muxer.start()
        muxerStarted = true
    }

    private fun write(isVideo: Boolean, buf: ByteBuffer, info: MediaCodec.BufferInfo) {
        synchronized(lock) {
            if (!muxerStarted) return // samples before both tracks are ready are dropped
            if (baseUs < 0) baseUs = info.presentationTimeUs
            var pts = info.presentationTimeUs - baseUs
            if (pts < 0) return
            // Each track's timestamps must only go forward.
            if (isVideo) { if (pts <= lastVideoUs) pts = lastVideoUs + 1; lastVideoUs = pts }
            else { if (pts <= lastAudioUs) pts = lastAudioUs + 1; lastAudioUs = pts }
            val out = MediaCodec.BufferInfo().apply { set(info.offset, info.size, pts, info.flags) }
            buf.position(info.offset)
            buf.limit(info.offset + info.size)
            runCatching {
                muxer.writeSampleData(if (isVideo) videoTrack else audioTrack, buf, out)
                if (isVideo) videoSamples++
            }
        }
    }

    companion object {
        const val SAMPLE_RATE = 48_000
        private const val FRAMES_PER_READ = 1024
    }
}
