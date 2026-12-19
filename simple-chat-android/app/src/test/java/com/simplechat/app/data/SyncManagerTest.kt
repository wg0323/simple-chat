package com.simplechat.app.data

import com.google.gson.Gson
import com.simplechat.app.data.model.ApiEnvelope
import com.simplechat.app.data.model.CallDto
import com.simplechat.app.data.model.CallTokenDto
import com.simplechat.app.data.model.ConversationDto
import com.simplechat.app.data.model.FriendDto
import com.simplechat.app.data.model.LoginRequest
import com.simplechat.app.data.model.LoginResponse
import com.simplechat.app.data.model.MediaDto
import com.simplechat.app.data.model.MessageDto
import com.simplechat.app.data.model.MomentCommentDto
import com.simplechat.app.data.model.MomentDto
import com.simplechat.app.data.model.MomentLikeDto
import com.simplechat.app.data.model.MomentPageDto
import com.simplechat.app.data.model.RefreshRequest
import com.simplechat.app.data.model.RegisterRequest
import com.simplechat.app.data.model.UserDto
import kotlinx.coroutines.runBlocking
import okhttp3.MultipartBody
import okhttp3.RequestBody
import org.junit.Assert.assertEquals
import org.junit.Test

class SyncManagerTest {

    @Test
    fun should_pull_from_local_watermark_when_server_last_seq_ahead() = runBlocking {
        val api = FakeApi()
        api.conversations = listOf(ConversationDto(id = "c1", lastSeq = "5"))
        api.pages = { _, afterSeq, _ ->
            if (afterSeq == "2") {
                listOf(message("m3", "3"), message("m4", "4"), message("m5", "5"))
            } else {
                emptyList()
            }
        }
        val store = LocalMessageStore().apply { mergeHistory("c1", listOf(message("m2", "2"))) }
        val manager = SyncManager(ChatRepository(api, Gson()), store)

        manager.sync()

        assertEquals(listOf("c1" to "2"), api.afterSeqRequests)
        assertEquals(listOf(200), api.limits)
        assertEquals(listOf("2", "3", "4", "5"), store.messages("c1").map { it.seq })
        assertEquals(5L, store.syncedSeq("c1"))
    }

    @Test
    fun should_page_until_batch_smaller_than_limit_when_gap_larger_than_page() = runBlocking {
        val api = FakeApi()
        api.conversations = listOf(ConversationDto(id = "c1", lastSeq = "202"))
        api.pages = { _, afterSeq, _ ->
            when (afterSeq) {
                "1" -> (2..201).map { message("m$it", "$it") }
                "201" -> listOf(message("m202", "202"))
                else -> emptyList()
            }
        }
        val store = LocalMessageStore().apply { mergeHistory("c1", listOf(message("m1", "1"))) }
        val manager = SyncManager(ChatRepository(api, Gson()), store)

        manager.sync()

        assertEquals(listOf("c1" to "1", "c1" to "201"), api.afterSeqRequests)
        assertEquals(listOf(200, 200), api.limits)
        assertEquals(202, store.messages("c1").size)
        assertEquals(202L, store.syncedSeq("c1"))
    }

    @Test
    fun should_skip_conversation_without_local_watermark() = runBlocking {
        val api = FakeApi()
        api.conversations = listOf(ConversationDto(id = "c1", lastSeq = "5"))
        val manager = SyncManager(ChatRepository(api, Gson()), LocalMessageStore())

        manager.sync()

        assertEquals(emptyList<Pair<String, String?>>(), api.afterSeqRequests)
    }

    @Test
    fun should_skip_conversation_when_local_already_caught_up() = runBlocking {
        val api = FakeApi()
        api.conversations = listOf(ConversationDto(id = "c1", lastSeq = "5"))
        val store = LocalMessageStore().apply { mergeHistory("c1", listOf(message("m5", "5"))) }
        val manager = SyncManager(ChatRepository(api, Gson()), store)

        manager.sync()

        assertEquals(emptyList<Pair<String, String?>>(), api.afterSeqRequests)
    }

    @Test
    fun should_pull_when_conversation_last_seq_missing() = runBlocking {
        val api = FakeApi()
        api.conversations = listOf(ConversationDto(id = "c1", lastSeq = null))
        api.pages = { _, afterSeq, _ ->
            if (afterSeq == "1") listOf(message("m2", "2")) else emptyList()
        }
        val store = LocalMessageStore().apply { mergeHistory("c1", listOf(message("m1", "1"))) }
        val manager = SyncManager(ChatRepository(api, Gson()), store)

        manager.sync()

        assertEquals(listOf("1", "2"), store.messages("c1").map { it.seq })
    }

    @Test
    fun should_continue_next_conversation_when_one_conversation_fails() = runBlocking {
        val api = FakeApi()
        api.conversations = listOf(
            ConversationDto(id = "c1", lastSeq = "5"),
            ConversationDto(id = "c2", lastSeq = "3"),
        )
        api.pages = { conversationId, afterSeq, _ ->
            if (conversationId == "c1") {
                throw IllegalStateException("network error")
            }
            if (afterSeq == "1") {
                listOf(message("c2m2", "2"), message("c2m3", "3"))
            } else {
                emptyList()
            }
        }
        val store = LocalMessageStore().apply {
            mergeHistory("c1", listOf(message("c1m1", "1")))
            mergeHistory("c2", listOf(message("c2m1", "1")))
        }
        val manager = SyncManager(ChatRepository(api, Gson()), store)

        manager.sync()

        assertEquals(listOf("1"), store.messages("c1").map { it.seq })
        assertEquals(1L, store.syncedSeq("c1"))
        assertEquals(listOf("1", "2", "3"), store.messages("c2").map { it.seq })
        assertEquals(3L, store.syncedSeq("c2"))
    }

    @Test
    fun should_stop_when_full_page_does_not_advance_seq() = runBlocking {
        val api = FakeApi()
        api.conversations = listOf(ConversationDto(id = "c1", lastSeq = "5"))
        api.pages = { _, _, _ -> (1..200).map { message("m$it", "1") } }
        val store = LocalMessageStore().apply { mergeHistory("c1", listOf(message("m1", "1"))) }
        val manager = SyncManager(ChatRepository(api, Gson()), store)

        manager.sync()

        assertEquals(1, api.afterSeqRequests.size)
    }

    @Test
    fun should_fill_gap_when_single_conversation_sync_called() = runBlocking {
        val api = FakeApi()
        api.pages = { _, afterSeq, _ ->
            if (afterSeq == "1") listOf(message("m2", "2"), message("m3", "3")) else emptyList()
        }
        val store = LocalMessageStore().apply { mergeHistory("c1", listOf(message("m1", "1"))) }
        val manager = SyncManager(ChatRepository(api, Gson()), store)

        manager.syncConversation("c1")

        assertEquals(listOf("c1" to "1"), api.afterSeqRequests)
        assertEquals(3L, store.syncedSeq("c1"))
    }

    private fun message(id: String, seq: String): MessageDto =
        MessageDto(id = id, seq = seq, conversationId = "c1")

    private class FakeApi : ApiService {
        var conversations: List<ConversationDto> = emptyList()
        val afterSeqRequests = mutableListOf<Pair<String, String?>>()
        val limits = mutableListOf<Int>()
        var pages: (String, String?, Int) -> List<MessageDto> = { _, _, _ -> emptyList() }

        override suspend fun conversations(): ApiEnvelope<List<ConversationDto>> =
            ApiEnvelope(code = 0, data = conversations)

        override suspend fun messages(
            conversationId: String,
            beforeSeq: String?,
            afterSeq: String?,
            limit: Int,
        ): ApiEnvelope<List<MessageDto>> {
            afterSeqRequests += conversationId to afterSeq
            limits += limit
            return ApiEnvelope(code = 0, data = pages(conversationId, afterSeq, limit))
        }

        override suspend fun login(body: LoginRequest): ApiEnvelope<LoginResponse> = error("unused")

        override suspend fun register(body: RegisterRequest): ApiEnvelope<Any> = error("unused")

        override suspend fun logout(body: RefreshRequest): ApiEnvelope<Any> = error("unused")

        override suspend fun me(authorization: String): ApiEnvelope<UserDto> = error("unused")

        override suspend fun sendMessage(
            idempotencyKey: String,
            contentDigest: String,
            body: RequestBody,
        ): ApiEnvelope<MessageDto> = error("unused")

        override suspend fun markRead(
            conversationId: String,
            idempotencyKey: String,
            contentDigest: String,
            body: RequestBody,
        ): ApiEnvelope<Any> = error("unused")

        override suspend fun friends(): ApiEnvelope<List<FriendDto>> = error("unused")

        override suspend fun searchUsers(keyword: String): ApiEnvelope<List<UserDto>> = error("unused")

        override suspend fun userProfile(id: String): ApiEnvelope<UserDto> = error("unused")

        override suspend fun sendFriendRequest(
            idempotencyKey: String,
            contentDigest: String,
            body: RequestBody,
        ): ApiEnvelope<Any> = error("unused")

        override suspend fun friendRequests(
            type: String,
        ): ApiEnvelope<List<com.simplechat.app.data.model.FriendRequestDto>> = error("unused")

        override suspend fun acceptFriendRequest(
            idempotencyKey: String,
            id: String,
        ): ApiEnvelope<Any> = error("unused")

        override suspend fun rejectFriendRequest(
            idempotencyKey: String,
            id: String,
        ): ApiEnvelope<Any> = error("unused")

        override suspend fun myFriendQrCode(): ApiEnvelope<com.simplechat.app.data.model.FriendQrCodeDto> =
            error("unused")

        override suspend fun resolveFriendQr(
            token: String,
        ): ApiEnvelope<com.simplechat.app.data.model.FriendQrProfileDto> = error("unused")

        override suspend fun resetFriendQrCode(idempotencyKey: String): ApiEnvelope<Any> = error("unused")

        override suspend fun uploadMedia(
            idempotencyKey: String,
            contentDigest: String,
            type: String,
            file: MultipartBody.Part,
        ): ApiEnvelope<MediaDto> = error("unused")

        override suspend fun momentsFeed(beforeId: String?, limit: Int): ApiEnvelope<MomentPageDto> =
            error("unused")

        override suspend fun myMoments(beforeId: String?, limit: Int): ApiEnvelope<MomentPageDto> =
            error("unused")

        override suspend fun createMoment(
            idempotencyKey: String,
            contentDigest: String,
            body: RequestBody,
        ): ApiEnvelope<MomentDto> = error("unused")

        override suspend fun deleteMoment(id: String): ApiEnvelope<Any> = error("unused")

        override suspend fun likeMoment(idempotencyKey: String, id: String): ApiEnvelope<MomentLikeDto> =
            error("unused")

        override suspend fun unlikeMoment(id: String): ApiEnvelope<MomentLikeDto> = error("unused")

        override suspend fun momentComments(
            id: String,
            limit: Int,
        ): ApiEnvelope<List<MomentCommentDto>> = error("unused")

        override suspend fun createMomentComment(
            idempotencyKey: String,
            contentDigest: String,
            id: String,
            body: RequestBody,
        ): ApiEnvelope<MomentCommentDto> = error("unused")

        override suspend fun deleteMomentComment(id: String): ApiEnvelope<Any> = error("unused")

        override suspend fun startCall(
            idempotencyKey: String,
            contentDigest: String,
            body: RequestBody,
        ): ApiEnvelope<CallDto> = error("unused")

        override suspend fun acceptCall(idempotencyKey: String, id: String): ApiEnvelope<CallDto> =
            error("unused")

        override suspend fun rejectCall(idempotencyKey: String, id: String): ApiEnvelope<CallDto> =
            error("unused")

        override suspend fun cancelCall(idempotencyKey: String, id: String): ApiEnvelope<CallDto> =
            error("unused")

        override suspend fun endCall(idempotencyKey: String, id: String): ApiEnvelope<CallDto> =
            error("unused")

        override suspend fun call(id: String): ApiEnvelope<CallDto> = error("unused")

        override suspend fun callToken(id: String): ApiEnvelope<CallTokenDto> = error("unused")
    }
}
