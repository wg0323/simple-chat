package com.simplechat.app.data

import android.util.Base64
import com.google.gson.Gson
import com.simplechat.app.data.model.ConversationDto
import com.simplechat.app.data.model.FriendDto
import com.simplechat.app.data.model.ImageMessagePayload
import com.simplechat.app.data.model.MarkReadBody
import com.simplechat.app.data.model.MessageDto
import com.simplechat.app.data.model.MessageImage
import com.simplechat.app.data.model.SendMessageBody
import com.simplechat.app.data.model.VoiceMessagePayload
import com.simplechat.app.data.model.requireData
import com.simplechat.app.data.model.requireSuccess
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest
import java.util.UUID

class ChatRepository(
    private val api: ApiService,
    private val gson: Gson,
) {

    suspend fun conversations(): List<ConversationDto> = api.conversations().requireData()

    suspend fun messages(conversationId: String, beforeSeq: String? = null): List<MessageDto> =
        api.messages(conversationId, beforeSeq, null, PAGE_SIZE).requireData()

    suspend fun syncMessages(conversationId: String, afterSeq: Long, limit: Int): List<MessageDto> =
        api.messages(
            conversationId = conversationId,
            beforeSeq = null,
            afterSeq = afterSeq.toString(),
            limit = limit,
        ).requireData()

    suspend fun friends(): List<FriendDto> = api.friends().requireData()

    suspend fun sendText(conversationId: String, text: String, clientMsgId: String): MessageDto =
        send(
            conversationId = conversationId,
            type = TYPE_TEXT,
            content = gson.toJson(mapOf("text" to text)),
            clientMsgId = clientMsgId,
        )

    suspend fun sendImages(
        conversationId: String,
        images: List<MessageImage>,
        text: String?,
        clientMsgId: String,
    ): MessageDto = send(
        conversationId = conversationId,
        type = TYPE_IMAGE,
        content = gson.toJson(ImageMessagePayload(images = images, text = text?.takeIf { it.isNotBlank() })),
        clientMsgId = clientMsgId,
    )

    suspend fun sendVoice(
        conversationId: String,
        fileId: String,
        durationMs: Int,
        clientMsgId: String,
    ): MessageDto = send(
        conversationId = conversationId,
        type = TYPE_VOICE,
        content = gson.toJson(VoiceMessagePayload(fileId = fileId, durationMs = durationMs)),
        clientMsgId = clientMsgId,
    )

    private suspend fun send(
        conversationId: String,
        type: Int,
        content: String,
        clientMsgId: String,
    ): MessageDto {
        val body = SendMessageBody(
            conversationId = conversationId,
            type = type,
            content = content,
            clientMsgId = clientMsgId,
        )
        val bytes = gson.toJson(body).toByteArray(Charsets.UTF_8)
        return api.sendMessage(
            idempotencyKey = "msg-" + UUID.randomUUID(),
            contentDigest = digest(bytes),
            body = bytes.asJsonBody(),
        ).requireData()
    }

    suspend fun markRead(conversationId: String, seq: Long) {
        val bytes = gson.toJson(MarkReadBody(seq)).toByteArray(Charsets.UTF_8)
        api.markRead(
            conversationId = conversationId,
            idempotencyKey = "read-" + UUID.randomUUID(),
            contentDigest = digest(bytes),
            body = bytes.asJsonBody(),
        ).requireSuccess()
    }

    private fun ByteArray.asJsonBody(): RequestBody = toRequestBody(JSON_MEDIA_TYPE)

    private fun digest(bytes: ByteArray): String {
        val hash = MessageDigest.getInstance("SHA-256").digest(bytes)
        return "sha-256=:" + Base64.encodeToString(hash, Base64.NO_WRAP) + ":"
    }

    companion object {
        private const val PAGE_SIZE = 50
        private const val TYPE_TEXT = 1
        private const val TYPE_IMAGE = 2
        private const val TYPE_VOICE = 3
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
