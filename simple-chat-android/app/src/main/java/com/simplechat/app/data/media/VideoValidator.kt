package com.simplechat.app.data.media

import java.util.Locale

enum class VideoValidationError {
    NotMp4,
    TooLong,
    TooLarge,
    Unreadable,
}

/**
 * 朋友圈视频校验：MP4、不超过 15 秒、不超过 50MB。纯函数便于单测。
 */
object VideoValidator {

    const val MAX_DURATION_MS = 15_000L
    const val MAX_SIZE_BYTES = 50L * 1024 * 1024
    const val MAX_DURATION_SECONDS = 15

    fun validate(mimeType: String?, fileName: String?, sizeBytes: Long, durationMs: Long?): VideoValidationError? {
        val mime = mimeType?.lowercase(Locale.ROOT)
        val isMp4Name = fileName?.lowercase(Locale.ROOT)?.endsWith(".mp4") == true
        val isMp4Mime = mime == "video/mp4"
        val isOtherVideoMime = mime != null && mime.startsWith("video/") && mime != "video/mp4"
        if (isOtherVideoMime || (!isMp4Mime && !isMp4Name)) {
            return VideoValidationError.NotMp4
        }
        if (durationMs == null || durationMs <= 0L) {
            return VideoValidationError.Unreadable
        }
        if (durationMs > MAX_DURATION_MS) {
            return VideoValidationError.TooLong
        }
        if (sizeBytes > MAX_SIZE_BYTES) {
            return VideoValidationError.TooLarge
        }
        return null
    }
}
