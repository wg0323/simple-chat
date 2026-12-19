package com.simplechat.app.feature.moments

import com.simplechat.app.data.model.MomentCommentDto
import com.simplechat.app.data.model.MomentDto
import com.simplechat.app.data.model.MomentMediaDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class MomentsModelsTest {

    @Test
    fun should_mapMomentDto_when_commentsExceedPreviewLimit() {
        val dto = MomentDto(
            id = "100",
            userId = "1",
            authorNickname = "Alice",
            authorAvatarFileId = "200",
            content = "九宫格",
            mediaType = 1,
            mediaCount = 2,
            media = listOf(
                MomentMediaDto(mediaId = "301", type = 1, width = 1080, height = 1440),
                MomentMediaDto(mediaId = "302", type = 2, posterFileId = "303", width = 720, height = 1280, durationMs = 12_000),
            ),
            likeCount = 5,
            commentCount = 4,
            liked = true,
            mine = true,
            comments = listOf(
                MomentCommentDto(id = "401", authorNickname = "A", content = "c1", mine = false),
                MomentCommentDto(id = "402", authorNickname = "B", content = "c2", mine = true),
                MomentCommentDto(id = "403", authorNickname = "C", content = "c3", mine = false),
                MomentCommentDto(id = "404", authorNickname = "D", content = "c4", mine = false),
            ),
            createTime = "2026-12-19 10:00:00",
        )

        val ui = dto.toUi()

        assertEquals("100", ui.id)
        assertEquals("Alice", ui.authorName)
        assertEquals("200", ui.authorAvatarFileId)
        assertEquals("九宫格", ui.text)
        assertEquals(LocalDateTime.of(2026, 12, 19, 10, 0, 0), ui.createdAt)
        assertEquals(5, ui.likeCount)
        assertTrue(ui.liked)
        assertTrue(ui.mine)
        assertEquals(4, ui.commentCount)
        assertEquals(listOf("402", "403", "404"), ui.comments.map { it.id })
        assertEquals(2, ui.media.size)
        val photo = ui.media[0] as MomentMediaUi.Photo
        assertEquals("301", photo.fileId)
        assertEquals(1080, photo.width)
        assertEquals(1440, photo.height)
        val video = ui.media[1] as MomentMediaUi.Video
        assertEquals("302", video.fileId)
        assertEquals("303", video.posterFileId)
        assertEquals(12_000, video.durationMs)
        assertEquals(720, video.width)
        assertEquals(1280, video.height)
    }

    @Test
    fun should_handleNullCollections_when_mappingMinimalDto() {
        val ui = MomentDto(id = "1", content = "hi").toUi()

        assertTrue(ui.media.isEmpty())
        assertTrue(ui.comments.isEmpty())
        assertNull(ui.createdAt)
        assertFalse(ui.mine)
    }
}
