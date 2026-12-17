package com.simplechat.app.data

import com.simplechat.app.data.model.MessageDto

/**
 * 本地消息缓存：按会话保存服务端消息并按 seq 连续推进同步水位。
 * 水位表示该会话到该 seq 为止已连续同步；重连补拉以水位为 afterSeq，避免空洞被跳过。
 * 目前是进程内缓存；Room 持久化按设计文档继续后置。
 */
class LocalMessageStore {

    private val messagesByConversation = HashMap<String, LinkedHashMap<String, MessageDto>>()
    private val watermarks = HashMap<String, Long>()

    /**
     * 合并增量消息（推送/补拉/发送结果），水位仅在 seq 连续时推进。
     */
    @Synchronized
    fun merge(conversationId: String, incoming: List<MessageDto>) {
        if (conversationId.isBlank() || incoming.isEmpty()) {
            return
        }
        storeLocked(conversationId, incoming)
        advanceContiguousLocked(conversationId)
    }

    /**
     * 合并历史消息：会话尚无水位时以本页最大 seq 建立基线，之后只按连续 seq 推进。
     */
    @Synchronized
    fun mergeHistory(conversationId: String, incoming: List<MessageDto>) {
        if (conversationId.isBlank() || incoming.isEmpty()) {
            return
        }
        storeLocked(conversationId, incoming)
        if (!watermarks.containsKey(conversationId)) {
            val maxSeq = incoming.mapNotNull { it.seq?.toLongOrNull() }.maxOrNull() ?: return
            watermarks[conversationId] = maxSeq
        }
        advanceContiguousLocked(conversationId)
    }

    @Synchronized
    fun syncedSeq(conversationId: String): Long? = watermarks[conversationId]

    @Synchronized
    fun messages(conversationId: String): List<MessageDto> {
        val stored = messagesByConversation[conversationId] ?: return emptyList()
        return stored.values.sortedBy { it.seq?.toLongOrNull() ?: Long.MAX_VALUE }
    }

    @Synchronized
    fun clear() {
        messagesByConversation.clear()
        watermarks.clear()
    }

    private fun storeLocked(conversationId: String, incoming: List<MessageDto>) {
        val stored = messagesByConversation.getOrPut(conversationId) { LinkedHashMap() }
        for (message in incoming) {
            val key = dedupeKey(message) ?: continue
            stored[key] = message
        }
    }

    private fun advanceContiguousLocked(conversationId: String) {
        val stored = messagesByConversation[conversationId] ?: return
        var watermark = watermarks[conversationId] ?: return
        while (stored.containsKey(seqKey(watermark + 1))) {
            watermark++
        }
        watermarks[conversationId] = watermark
    }

    private fun dedupeKey(message: MessageDto): String? {
        message.seq?.toLongOrNull()?.let { return seqKey(it) }
        return message.id?.takeIf { it.isNotBlank() }?.let { "id:$it" }
    }

    private fun seqKey(seq: Long): String = "seq:$seq"
}
