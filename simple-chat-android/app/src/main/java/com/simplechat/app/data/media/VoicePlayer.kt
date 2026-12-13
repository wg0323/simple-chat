package com.simplechat.app.data.media

import android.content.Context
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException

/**
 * 语音播放：先用带登录态的 OkHttp 下载到 cacheDir，再交给 MediaPlayer 播放。
 * MediaPlayer 的 HTTP 源无法携带 Authorization，因此不走直连。
 */
class VoicePlayer(
    private val context: Context,
    private val httpClient: OkHttpClient,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    private val _playingId = MutableStateFlow<String?>(null)
    val playingId: StateFlow<String?> = _playingId.asStateFlow()

    private var player: MediaPlayer? = null

    suspend fun toggle(messageId: String, url: String) {
        if (_playingId.value == messageId) {
            stop()
            return
        }
        stop()
        val mediaPlayer = MediaPlayer()
        player = mediaPlayer
        _playingId.value = messageId
        try {
            val file = cacheVoice(messageId, url)
            mediaPlayer.setOnPreparedListener { it.start() }
            mediaPlayer.setOnCompletionListener { stop() }
            mediaPlayer.setOnErrorListener { _, _, _ ->
                stop()
                true
            }
            mediaPlayer.setDataSource(file.absolutePath)
            mediaPlayer.prepareAsync()
        } catch (_: Exception) {
            stop()
        }
    }

    fun stop() {
        val active = player
        player = null
        _playingId.value = null
        if (active != null) {
            try {
                active.stop()
            } catch (_: Exception) {
                // 尚未进入播放状态时 stop() 会抛异常，直接释放。
            }
            active.release()
        }
    }

    private suspend fun cacheVoice(messageId: String, url: String): File = withContext(ioDispatcher) {
        val file = File(context.cacheDir, "voice_play_" + messageId.hashCode() + ".m4a")
        if (file.exists() && file.length() > 0L) {
            return@withContext file
        }
        val request = Request.Builder().url(url).build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("语音下载失败：" + response.code)
            }
            val body = response.body ?: throw IOException("语音响应为空")
            file.outputStream().use { output ->
                body.byteStream().copyTo(output)
            }
        }
        file
    }
}
