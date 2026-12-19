package com.simplechat.app.data.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VideoValidatorTest {

    @Test
    fun should_accept_when_mp4WithinLimits() {
        assertNull(VideoValidator.validate("video/mp4", "clip.mp4", 10L * 1024 * 1024, 10_000L))
        assertNull(VideoValidator.validate("video/mp4", "clip.mp4", VideoValidator.MAX_SIZE_BYTES, 15_000L))
    }

    @Test
    fun should_rejectNotMp4_when_mimeIsOtherVideo() {
        assertEquals(
            VideoValidationError.NotMp4,
            VideoValidator.validate("video/3gpp", "clip.3gp", 1024L, 5_000L),
        )
        assertEquals(
            VideoValidationError.NotMp4,
            VideoValidator.validate("video/quicktime", "clip.mov", 1024L, 5_000L),
        )
    }

    @Test
    fun should_accept_when_mimeMissingButMp4FileName() {
        assertNull(VideoValidator.validate(null, "clip.MP4", 1024L, 5_000L))
    }

    @Test
    fun should_rejectTooLong_when_durationOver15Seconds() {
        assertEquals(
            VideoValidationError.TooLong,
            VideoValidator.validate("video/mp4", "clip.mp4", 1024L, 15_001L),
        )
    }

    @Test
    fun should_rejectTooLarge_when_sizeOver50MB() {
        assertEquals(
            VideoValidationError.TooLarge,
            VideoValidator.validate("video/mp4", "clip.mp4", VideoValidator.MAX_SIZE_BYTES + 1, 5_000L),
        )
    }

    @Test
    fun should_rejectUnreadable_when_durationMissing() {
        assertEquals(
            VideoValidationError.Unreadable,
            VideoValidator.validate("video/mp4", "clip.mp4", 1024L, null),
        )
        assertEquals(
            VideoValidationError.Unreadable,
            VideoValidator.validate("video/mp4", "clip.mp4", 1024L, 0L),
        )
    }
}
