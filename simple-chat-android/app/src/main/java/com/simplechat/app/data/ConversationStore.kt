package com.simplechat.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.simplechat.app.data.model.ConversationDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val Context.conversationDataStore: DataStore<Preferences> by preferencesDataStore(name = "conversations")

private val KEY_CONVERSATION_CACHE = stringPreferencesKey("conversation_cache")

internal data class ConversationCacheSnapshot(
    val userId: String? = null,
    val conversations: List<ConversationDto>? = null,
)

/**
 * 会话列表本地缓存：按用户持久化最近一次成功的会话列表，离线或接口报错时仍可展示。
 * 同时记录本地已读位点，进入会话后先清零角标，服务端旧响应不会把未读刷回来。
 */
class ConversationStore(
    private val context: Context,
    private val gson: Gson,
    private val userIdProvider: () -> String?,
) {
    private val _conversations = MutableStateFlow<List<ConversationDto>>(emptyList())
    val conversations: StateFlow<List<ConversationDto>> = _conversations.asStateFlow()

    private val mutex = Mutex()
    private var loadedUserId: String? = null
    private val readMarks = HashMap<String, String>()

    suspend fun load() = mutex.withLock {
        val userId = currentUserId() ?: return@withLock
        ensureLoadedLocked(userId)
    }

    suspend fun replace(conversations: List<ConversationDto>) = mutex.withLock {
        val userId = currentUserId() ?: return@withLock
        ensureLoadedLocked(userId)
        val (merged, remaining) = applyReadMarks(conversations, readMarks)
        readMarks.clear()
        readMarks.putAll(remaining)
        _conversations.value = merged
        writeLocked(userId, merged)
    }

    suspend fun markRead(conversationId: String, seq: String? = null) = mutex.withLock {
        if (conversationId.isBlank()) return@withLock
        val userId = currentUserId() ?: return@withLock
        ensureLoadedLocked(userId)
        val current = _conversations.value
        val targetSeq = seq ?: current.firstOrNull { it.id == conversationId }?.lastSeq
        if (targetSeq != null) {
            readMarks[conversationId] = targetSeq
        }
        val updated = current.map {
            if (it.id == conversationId) it.copy(unread = 0) else it
        }
        if (updated != current) {
            _conversations.value = updated
            writeLocked(userId, updated)
        }
    }

    suspend fun clear() = mutex.withLock {
        loadedUserId = null
        readMarks.clear()
        _conversations.value = emptyList()
        try {
            context.conversationDataStore.edit { it.remove(KEY_CONVERSATION_CACHE) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 本地缓存清理失败不影响退出登录。
        }
    }

    private suspend fun ensureLoadedLocked(userId: String) {
        if (loadedUserId == userId) {
            return
        }
        val raw = try {
            context.conversationDataStore.data.first()[KEY_CONVERSATION_CACHE]
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        loadedUserId = userId
        val snapshot = parseSnapshot(raw)
        if (snapshot?.userId == userId) {
            val (merged, remaining) = applyReadMarks(snapshot.conversations.orEmpty(), readMarks)
            readMarks.clear()
            readMarks.putAll(remaining)
            _conversations.value = merged
        } else {
            _conversations.value = emptyList()
        }
    }

    private suspend fun writeLocked(userId: String, conversations: List<ConversationDto>) {
        val raw = gson.toJson(ConversationCacheSnapshot(userId = userId, conversations = conversations))
        try {
            context.conversationDataStore.edit { it[KEY_CONVERSATION_CACHE] = raw }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 缓存落盘失败不阻塞会话列表展示。
        }
    }

    private fun parseSnapshot(raw: String?): ConversationCacheSnapshot? {
        if (raw.isNullOrBlank()) {
            return null
        }
        return try {
            gson.fromJson(raw, ConversationCacheSnapshot::class.java)
        } catch (_: Exception) {
            null
        }
    }

    private fun currentUserId(): String? = userIdProvider()?.takeIf { it.isNotBlank() }
}
