package com.simplechat.app.data.media

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import java.io.File
import java.util.UUID

data class RecordedVoice(
    val file: File,
    val durationMs: Long,
)

/**
 * 语音录制：AAC / 16kHz / 单声道 / 最长 60s，文件落在 cacheDir。
 */
class VoiceRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var target: File? = null
    private var startedAt = 0L

    fun start(): Boolean {
        if (recorder != null) {
            return false
        }
        val file = File(context.cacheDir, "voice_" + UUID.randomUUID() + ".m4a")
        val mediaRecorder = createRecorder()
        return try {
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(SAMPLE_RATE)
                setAudioChannels(CHANNEL_COUNT)
                setAudioEncodingBitRate(BIT_RATE)
                setMaxDuration(MAX_DURATION_MS.toInt())
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            target = file
            startedAt = SystemClock.elapsedRealtime()
            true
        } catch (_: Exception) {
            mediaRecorder.release()
            file.delete()
            false
        }
    }

    fun stop(): RecordedVoice? {
        val active = recorder ?: return null
        val file = target
        val elapsed = SystemClock.elapsedRealtime() - startedAt
        recorder = null
        target = null
        return try {
            active.stop()
            active.release()
            file?.takeIf { it.exists() && it.length() > 0L }?.let {
                RecordedVoice(it, elapsed.coerceAtMost(MAX_DURATION_MS))
            }
        } catch (_: Exception) {
            active.release()
            // setMaxDuration 自动停止后 stop() 会抛异常，已写出的文件仍可发送。
            file?.takeIf { it.exists() && it.length() > 0L }?.let {
                RecordedVoice(it, MAX_DURATION_MS)
            }
        }
    }

    fun cancel() {
        val active = recorder ?: return
        recorder = null
        target?.delete()
        target = null
        try {
            active.stop()
        } catch (_: Exception) {
            // 未开始或已自动停止时忽略。
        }
        active.release()
    }

    @Suppress("DEPRECATION")
    private fun createRecorder(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            MediaRecorder()
        }

    companion object {
        const val MAX_DURATION_MS = 60_000L
        private const val SAMPLE_RATE = 16_000
        private const val CHANNEL_COUNT = 1
        private const val BIT_RATE = 32_000
    }
}
