package com.simplechat.app.data.media

import android.net.Uri
import android.util.Base64
import com.simplechat.app.data.ApiService
import com.simplechat.app.data.model.MediaDto
import com.simplechat.app.data.model.requireData
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.security.MessageDigest
import java.util.UUID

/**
 * 媒体准备与上传：图片先压缩，语音直接用录音文件，视频边上传边回报进度。
 */
class MediaRepository(
    private val api: ApiService,
    private val imageCompressor: ImageCompressor,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    suspend fun prepareImage(uri: Uri): PreparedImage? = imageCompressor.compress(uri)

    suspend fun uploadImage(image: PreparedImage): MediaDto =
        upload(image.file, "image.jpg", IMAGE_MIME, TYPE_IMAGE)

    suspend fun uploadVoice(file: File): MediaDto =
        upload(file, "voice.m4a", VOICE_MIME, TYPE_VOICE)

    suspend fun uploadVideo(file: File, onProgress: (Int) -> Unit): MediaDto {
        val digest = withContext(ioDispatcher) { digest(file) }
        val body = ProgressRequestBody(file, VIDEO_MIME.toMediaType(), onProgress)
        val part = MultipartBody.Part.createFormData("file", "video.mp4", body)
        return api.uploadMedia(
            idempotencyKey = "media-" + UUID.randomUUID(),
            contentDigest = digest,
            type = TYPE_VIDEO,
            file = part,
        ).requireData()
    }

    private suspend fun upload(file: File, fileName: String, mimeType: String, type: String): MediaDto {
        val bytes = withContext(ioDispatcher) { file.readBytes() }
        val part = MultipartBody.Part.createFormData(
            name = "file",
            filename = fileName,
            body = bytes.toRequestBody(mimeType.toMediaType()),
        )
        return api.uploadMedia(
            idempotencyKey = "media-" + UUID.randomUUID(),
            contentDigest = digest(bytes),
            type = type,
            file = part,
        ).requireData()
    }

    private fun digest(bytes: ByteArray): String {
        val hash = MessageDigest.getInstance("SHA-256").digest(bytes)
        return "sha-256=:" + Base64.encodeToString(hash, Base64.NO_WRAP) + ":"
    }

    private fun digest(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) {
                    break
                }
                md.update(buffer, 0, read)
            }
        }
        return "sha-256=:" + Base64.encodeToString(md.digest(), Base64.NO_WRAP) + ":"
    }

    companion object {
        private const val IMAGE_MIME = "image/jpeg"
        private const val VOICE_MIME = "audio/mp4"
        private const val VIDEO_MIME = "video/mp4"
        private const val TYPE_IMAGE = "image"
        private const val TYPE_VOICE = "voice"
        private const val TYPE_VIDEO = "video"
    }
}
