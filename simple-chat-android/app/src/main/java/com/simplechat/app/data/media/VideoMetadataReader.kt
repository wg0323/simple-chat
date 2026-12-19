package com.simplechat.app.data.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class VideoProbe(
    val fileName: String?,
    val mimeType: String?,
    val sizeBytes: Long,
    val durationMs: Long?,
    val width: Int,
    val height: Int,
)

/**
 * 视频元数据读取、缓存导入与首帧封面截取。
 */
class VideoMetadataReader(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    /**
     * 读取视频来源的文件名、MIME、大小、时长与尺寸；无法解析返回 null。
     */
    suspend fun probe(uri: Uri): VideoProbe? = withContext(ioDispatcher) {
        val resolver = context.contentResolver
        var displayName: String? = null
        var sizeBytes = -1L
        try {
            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIndex >= 0) {
                        displayName = cursor.getString(nameIndex)
                    }
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                        sizeBytes = cursor.getLong(sizeIndex)
                    }
                }
            }
        } catch (_: Exception) {
            // 部分 Provider 不支持查询列，退回 AssetFileDescriptor 或复制时再校验大小
        }
        if (sizeBytes < 0) {
            try {
                resolver.openAssetFileDescriptor(uri, "r")?.use { descriptor ->
                    if (descriptor.length >= 0) {
                        sizeBytes = descriptor.length
                    }
                }
            } catch (_: Exception) {
                // 忽略无法读取的大小，后续复制时按上限校验
            }
        }
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
            var width = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 0
            var height = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 0
            val rotation = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0
            if (rotation == 90 || rotation == 270) {
                val swapped = width
                width = height
                height = swapped
            }
            VideoProbe(
                fileName = displayName,
                mimeType = resolver.getType(uri),
                sizeBytes = sizeBytes,
                durationMs = durationMs,
                width = width,
                height = height,
            )
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
                // release 失败不影响结果
            }
        }
    }

    /**
     * 复制视频到应用缓存目录 videos/，超过 50MB 或读取失败返回 null 并清理半成品。
     */
    suspend fun copyToCache(uri: Uri): File? = withContext(ioDispatcher) {
        val dir = File(context.cacheDir, VIDEO_DIR).apply { mkdirs() }
        val target = File(dir, "clip_" + UUID.randomUUID() + ".mp4")
        var tooLarge = false
        try {
            val source = context.contentResolver.openInputStream(uri)
            if (source == null) {
                return@withContext null
            }
            source.use { input ->
                FileOutputStream(target).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) {
                            break
                        }
                        total += read
                        if (total > VideoValidator.MAX_SIZE_BYTES) {
                            tooLarge = true
                            break
                        }
                        output.write(buffer, 0, read)
                    }
                }
            }
        } catch (_: Exception) {
            target.delete()
            return@withContext null
        }
        if (tooLarge) {
            target.delete()
            return@withContext null
        }
        target
    }

    /**
     * 截取首帧并压缩为 JPEG 封面，最长边 1024px。
     */
    suspend fun extractPoster(file: File): File? = withContext(ioDispatcher) {
        val retriever = MediaMetadataRetriever()
        var frame: Bitmap? = null
        try {
            retriever.setDataSource(file.absolutePath)
            frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
                ?: return@withContext null
            val scaled = scaleDown(frame, POSTER_MAX_EDGE_PX)
            val dir = File(context.cacheDir, VIDEO_DIR).apply { mkdirs() }
            val poster = File(dir, "poster_" + UUID.randomUUID() + ".jpg")
            val saved = FileOutputStream(poster).use { output ->
                scaled.compress(Bitmap.CompressFormat.JPEG, POSTER_JPEG_QUALITY, output)
            }
            if (scaled !== frame) {
                scaled.recycle()
            }
            if (!saved) {
                poster.delete()
                return@withContext null
            }
            poster
        } catch (_: Exception) {
            null
        } finally {
            frame?.recycle()
            try {
                retriever.release()
            } catch (_: Exception) {
                // release 失败不影响结果
            }
        }
    }

    private fun scaleDown(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val maxSide = maxOf(bitmap.width, bitmap.height)
        if (maxSide <= maxEdge) {
            return bitmap
        }
        val ratio = maxEdge.toFloat() / maxSide
        val width = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val height = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }

    companion object {
        private const val VIDEO_DIR = "videos"
        private const val POSTER_MAX_EDGE_PX = 1024
        private const val POSTER_JPEG_QUALITY = 80
    }
}
