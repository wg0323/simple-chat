package com.simplechat.app.feature.moments

import com.simplechat.app.data.model.MomentCommentDto
import com.simplechat.app.data.model.MomentDto
import com.simplechat.app.data.model.MomentMediaDto
import java.time.LocalDateTime

data class MomentUi(
    val id: String,
    val authorName: String,
    val authorAvatarFileId: String?,
    val text: String,
    val media: List<MomentMediaUi>,
    val createdAt: LocalDateTime?,
    val likeCount: Int,
    val liked: Boolean,
    val commentCount: Int,
    val comments: List<MomentCommentUi>,
    val mine: Boolean,
)

sealed interface MomentMediaUi {
    val fileId: String
    val width: Int
    val height: Int

    data class Photo(
        override val fileId: String,
        override val width: Int,
        override val height: Int,
    ) : MomentMediaUi

    data class Video(
        override val fileId: String,
        val posterFileId: String?,
        override val width: Int,
        override val height: Int,
        val durationMs: Int,
    ) : MomentMediaUi
}

data class MomentCommentUi(
    val id: String,
    val authorName: String,
    val authorAvatarFileId: String?,
    val content: String,
    val mine: Boolean,
)

fun MomentDto.toUi(): MomentUi = MomentUi(
    id = id.orEmpty(),
    authorName = authorNickname.orEmpty(),
    authorAvatarFileId = authorAvatarFileId,
    text = content.orEmpty(),
    media = media.orEmpty().mapNotNull { it.toUi() },
    createdAt = parseMomentTime(createTime),
    likeCount = likeCount,
    liked = liked,
    commentCount = commentCount,
    comments = comments.orEmpty()
        .map { it.toUi() }
        .takeLast(MOMENT_COMMENT_PREVIEW_COUNT),
    mine = mine,
)

fun MomentCommentDto.toUi(): MomentCommentUi = MomentCommentUi(
    id = id.orEmpty(),
    authorName = authorNickname.orEmpty(),
    authorAvatarFileId = authorAvatarFileId,
    content = content.orEmpty(),
    mine = mine,
)

private fun MomentMediaDto.toUi(): MomentMediaUi? {
    val mediaId = mediaId ?: return null
    val mediaWidth = width ?: 0
    val mediaHeight = height ?: 0
    return if (type == MEDIA_TYPE_VIDEO) {
        MomentMediaUi.Video(
            fileId = mediaId,
            posterFileId = posterFileId,
            width = mediaWidth,
            height = mediaHeight,
            durationMs = durationMs ?: 0,
        )
    } else {
        MomentMediaUi.Photo(fileId = mediaId, width = mediaWidth, height = mediaHeight)
    }
}

private const val MEDIA_TYPE_VIDEO = 2
