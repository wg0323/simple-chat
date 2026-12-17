package com.simplechat.app.data

import com.simplechat.app.data.model.MessageDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * 重连补拉：ready 后先拉会话列表，再对每个有本地水位的会话用 afterSeq = 连续水位翻页补齐。
 */
class SyncManager(
    private val repository: ChatRepository,
    private val store: LocalMessageStore,
) {

    private val _synced = MutableSharedFlow<SyncedBatch>(extraBufferCapacity = SYNC_BUFFER)
    val synced: SharedFlow<SyncedBatch> = _synced.asSharedFlow()

    private val syncMutex = Mutex()

    suspend fun sync() = syncMutex.withLock {
        val conversations = repository.conversations()
        for (conversation in conversations) {
            val conversationId = conversation.id?.takeIf { it.isNotBlank() } ?: continue
            val localMaxSeq = store.syncedSeq(conversationId) ?: continue
            val serverLastSeq = conversation.lastSeq?.toLongOrNull()
            if (serverLastSeq != null && serverLastSeq <= localMaxSeq) {
                continue
            }
            try {
                syncConversation(conversationId, localMaxSeq)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // 单会话补拉失败保留水位，下次 ready 或进入会话页再补。
            }
        }
    }

    /**
     * 补拉单个会话（进入会话页时补洞），无本地水位时跳过。
     */
    suspend fun syncConversation(conversationId: String) = syncMutex.withLock {
        val localMaxSeq = store.syncedSeq(conversationId) ?: return@withLock
        try {
            syncConversation(conversationId, localMaxSeq)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 单会话补拉失败保留水位，下次 ready 或进入会话页再补。
        }
    }

    private suspend fun syncConversation(conversationId: String, localMaxSeq: Long) {
        var afterSeq = localMaxSeq
        while (true) {
            val page = repository.syncMessages(conversationId, afterSeq, SYNC_PAGE_SIZE)
            if (page.isEmpty()) {
                return
            }
            store.merge(conversationId, page)
            _synced.emit(SyncedBatch(conversationId, page))
            val nextSeq = page.mapNotNull { it.seq?.toLongOrNull() }.maxOrNull() ?: return
            if (page.size < SYNC_PAGE_SIZE || nextSeq <= afterSeq) {
                return
            }
            afterSeq = nextSeq
        }
    }

    companion object {
        private const val SYNC_PAGE_SIZE = 200
        private const val SYNC_BUFFER = 128
    }
}

data class SyncedBatch(
    val conversationId: String,
    val messages: List<MessageDto>,
)
