package com.simplechat.app.data

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.simplechat.app.data.model.ApiException
import com.simplechat.app.data.model.CreateCommentBody
import com.simplechat.app.data.model.CreateMomentBody
import com.simplechat.app.data.model.MomentCommentDto
import com.simplechat.app.data.model.MomentDto
import com.simplechat.app.data.model.MomentLikeDto
import com.simplechat.app.data.model.MomentMediaRequest
import com.simplechat.app.data.model.MomentPageDto
import com.simplechat.app.data.model.requireData
import com.simplechat.app.data.model.requireSuccess
import kotlinx.coroutines.CancellationException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.security.MessageDigest
import java.util.Base64
import java.util.UUID

/**
 * 朋友圈数据访问：Feed/我的动态、发布、删除、点赞、评论。
 */
class MomentRepository(
    private val api: ApiService,
    private val gson: Gson,
) {

    suspend fun feed(beforeId: String?, limit: Int = PAGE_SIZE): MomentPageDto =
        call { api.momentsFeed(beforeId, limit).requireData() }

    suspend fun mine(beforeId: String?, limit: Int = PAGE_SIZE): MomentPageDto =
        call { api.myMoments(beforeId, limit).requireData() }

    suspend fun createMoment(
        content: String,
        media: List<MomentMediaRequest>,
        idempotencyKey: String,
    ): MomentDto {
        val bytes = gson.toJson(CreateMomentBody(content, media)).toByteArray(Charsets.UTF_8)
        return call {
            api.createMoment(
                idempotencyKey = idempotencyKey,
                contentDigest = contentDigest(bytes),
                body = bytes.toRequestBody(JSON_MEDIA_TYPE),
            ).requireData()
        }
    }

    suspend fun deleteMoment(momentId: String) {
        call { api.deleteMoment(momentId).requireSuccess() }
    }

    suspend fun like(momentId: String): MomentLikeDto =
        call { api.likeMoment("moment-like-" + UUID.randomUUID(), momentId).requireData() }

    suspend fun unlike(momentId: String): MomentLikeDto =
        call { api.unlikeMoment(momentId).requireData() }

    suspend fun comments(momentId: String): List<MomentCommentDto> =
        call { api.momentComments(momentId, COMMENT_PAGE_SIZE).requireData() }

    suspend fun addComment(momentId: String, content: String): MomentCommentDto {
        val bytes = gson.toJson(CreateCommentBody(content)).toByteArray(Charsets.UTF_8)
        return call {
            api.createMomentComment(
                idempotencyKey = "moment-comment-" + UUID.randomUUID(),
                contentDigest = contentDigest(bytes),
                id = momentId,
                body = bytes.toRequestBody(JSON_MEDIA_TYPE),
            ).requireData()
        }
    }

    suspend fun deleteComment(commentId: String) {
        call { api.deleteMomentComment(commentId).requireSuccess() }
    }

    private suspend fun <T> call(block: suspend () -> T): T {
        return try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            throw e.toApiException()
        }
    }

    private fun HttpException.toApiException(): ApiException {
        val body = response()?.errorBody()?.string()
        val message = try {
            body?.let { JsonParser.parseString(it).asJsonObject.get("message")?.asString }
        } catch (_: Exception) {
            null
        }
        return ApiException(message?.takeIf { it.isNotBlank() } ?: "请求失败（${code()}）")
    }

    companion object {
        private const val PAGE_SIZE = 10
        private const val COMMENT_PAGE_SIZE = 100
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun contentDigest(bytes: ByteArray): String {
            val hash = MessageDigest.getInstance("SHA-256").digest(bytes)
            return "sha-256=:" + Base64.getEncoder().encodeToString(hash) + ":"
        }
    }
}
