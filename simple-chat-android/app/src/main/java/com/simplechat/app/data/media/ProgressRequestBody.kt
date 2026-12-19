package com.simplechat.app.data.media

import okhttp3.MediaType
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.File

/**
 * 带上传进度的请求体：按 0~100 回调已写入的字节百分比。
 */
class ProgressRequestBody(
    private val file: File,
    private val contentType: MediaType,
    private val onProgress: (Int) -> Unit,
) : RequestBody() {

    override fun contentType(): MediaType = contentType

    override fun contentLength(): Long = file.length()

    override fun writeTo(sink: BufferedSink) {
        val total = file.length().coerceAtLeast(1L)
        var uploaded = 0L
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        onProgress(0)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read < 0) {
                    break
                }
                sink.write(buffer, 0, read)
                uploaded += read
                onProgress(((uploaded * 100) / total).toInt().coerceIn(0, 100))
            }
        }
    }
}
