package com.simplechat.app.data

import com.simplechat.app.data.model.ConversationDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CachedConversation(
    val title: String,
    val isGroup: Boolean,
)

/**
 * 会话标题缓存：通知只带 conversationId，需要本地标题才能展示可读文案。
 */
class ConversationTitleCache {

    private val _items = MutableStateFlow<Map<String, CachedConversation>>(emptyMap())
    val items: StateFlow<Map<String, CachedConversation>> = _items.asStateFlow()

    fun update(conversations: List<ConversationDto>) {
        val fresh = conversations.mapNotNull { conversation ->
            val id = conversation.id?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            id to CachedConversation(
                title = conversation.title?.takeIf { it.isNotBlank() }.orEmpty(),
                isGroup = conversation.type == TYPE_GROUP,
            )
        }.toMap()
        if (fresh.isNotEmpty()) {
            _items.update { it + fresh }
        }
    }

    fun put(conversationId: String, title: String, isGroup: Boolean) {
        if (conversationId.isBlank()) {
            return
        }
        _items.update {
            it + (conversationId to CachedConversation(title = title, isGroup = isGroup))
        }
    }

    fun get(conversationId: String): CachedConversation? = _items.value[conversationId]

    fun clear() {
        _items.value = emptyMap()
    }

    companion object {
        private const val TYPE_GROUP = 2
    }
}
