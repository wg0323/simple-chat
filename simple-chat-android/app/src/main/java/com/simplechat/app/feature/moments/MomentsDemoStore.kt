package com.simplechat.app.feature.moments

import com.simplechat.app.ui.components.AvatarCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * 朋友圈静态效果的本地数据源：所有修改只存在于内存，不访问后端。
 */
class MomentsDemoStore(
    initial: List<MomentUi> = sampleMoments(),
    private val selfName: String = "Alice",
    private val selfAvatarRes: Int = AvatarCatalog.self,
) {
    private val _moments = MutableStateFlow(initial)
    val moments: StateFlow<List<MomentUi>> = _moments.asStateFlow()

    private var sequence = initial.size + 1

    fun toggleLike(momentId: String) {
        _moments.update { list ->
            list.map { moment ->
                if (moment.id != momentId) {
                    moment
                } else {
                    val liked = !moment.liked
                    val delta = if (liked) 1 else -1
                    moment.copy(liked = liked, likeCount = (moment.likeCount + delta).coerceAtLeast(0))
                }
            }
        }
    }

    fun addComment(momentId: String, content: String) {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) {
            return
        }
        _moments.update { list ->
            list.map { moment ->
                if (moment.id != momentId) {
                    moment
                } else {
                    moment.copy(
                        comments = moment.comments + MomentCommentUi(
                            id = newId("comment"),
                            author = selfName,
                            authorAvatarRes = selfAvatarRes,
                            content = trimmed,
                            mine = true,
                        ),
                    )
                }
            }
        }
    }

    fun deleteComment(momentId: String, commentId: String) {
        _moments.update { list ->
            list.map { moment ->
                if (moment.id == momentId) {
                    moment.copy(comments = moment.comments.filterNot { it.id == commentId })
                } else {
                    moment
                }
            }
        }
    }

    fun deleteMoment(momentId: String) {
        _moments.update { list -> list.filterNot { it.id == momentId } }
    }

    fun publish(draft: PublishDraft) {
        val content = draft.text.trim()
        if (content.isEmpty() && draft.media.isEmpty()) {
            return
        }
        val moment = MomentUi(
            id = newId("moment"),
            authorName = selfName,
            authorAvatarRes = selfAvatarRes,
            text = content,
            media = draft.media,
            timeLabel = "刚刚",
            likeCount = 0,
            liked = false,
            comments = emptyList(),
            mine = true,
        )
        _moments.update { list -> listOf(moment) + list }
    }

    private fun newId(prefix: String): String = "$prefix-${sequence++}"
}
