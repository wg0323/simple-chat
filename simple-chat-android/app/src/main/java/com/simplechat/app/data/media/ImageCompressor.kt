package com.simplechat.app.data.media

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.graphics.drawable.toBitmap
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class PreparedImage(
    val file: File,
    val width: Int,
    val height: Int,
)

/**
 * 图片压缩：Coil 负责采样与 EXIF 方向，最长边 1600px，JPEG 80%。
 */
class ImageCompressor(
    private val context: Context,
    private val imageLoader: ImageLoader,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    suspend fun compress(uri: Uri): PreparedImage? = withContext(ioDispatcher) {
        val request = ImageRequest.Builder(context)
            .data(uri)
            .size(MAX_EDGE_PX)
            .allowHardware(false)
            .build()
        val result = imageLoader.execute(request) as? SuccessResult ?: return@withContext null
        val bitmap = result.drawable.toBitmap()
        val width = bitmap.width
        val height = bitmap.height
        val file = File(context.cacheDir, "img_" + UUID.randomUUID() + ".jpg")
        val compressed = try {
            FileOutputStream(file).use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            }
        } finally {
            bitmap.recycle()
        }
        if (compressed) {
            PreparedImage(file = file, width = width, height = height)
        } else {
            file.delete()
            null
        }
    }

    companion object {
        private const val MAX_EDGE_PX = 1600
        private const val JPEG_QUALITY = 80
    }
}
