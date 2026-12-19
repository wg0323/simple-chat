package com.simplechat.app.data

import com.simplechat.app.data.model.ConversationDto

/**
 * 合并本地已读标记：服务端 lastSeq 与已读时的 seq 一致时强制未读为 0，
 * 避免已读接口尚未落库的旧响应把角标刷回来；lastSeq 前进说明有新消息，丢弃标记恢复服务端未读。
 */
internal fun applyReadMarks(
    conversations: List<ConversationDto>,
    readMarks: Map<String, String>,
): Pair<List<ConversationDto>, Map<String, String>> {
    if (readMarks.isEmpty()) {
        return conversations to emptyMap()
    }
    val remaining = readMarks.toMutableMap()
    val merged = conversations.map { conversation ->
        val id = conversation.id ?: return@map conversation
        val markedSeq = remaining[id] ?: return@map conversation
        val lastSeq = conversation.lastSeq
        if (lastSeq == null || lastSeq == markedSeq) {
            return@map conversation.copy(unread = 0)
        }
        remaining.remove(id)
        conversation
    }
    return merged to remaining.toMap()
}
