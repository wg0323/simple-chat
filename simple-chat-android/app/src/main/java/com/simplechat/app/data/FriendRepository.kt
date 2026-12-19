package com.simplechat.app.data

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.simplechat.app.data.model.ApiException
import com.simplechat.app.data.model.FriendQrCodeDto
import com.simplechat.app.data.model.FriendQrProfileDto
import com.simplechat.app.data.model.FriendRequestDto
import com.simplechat.app.data.model.SendFriendRequestBody
import com.simplechat.app.data.model.UserDto
import com.simplechat.app.data.model.requireData
import com.simplechat.app.data.model.requireSuccess
import kotlinx.coroutines.CancellationException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.security.MessageDigest
import java.util.Base64
import java.util.UUID

/**
 * 好友数据访问：搜索、资料、申请与好友二维码。
 */
class FriendRepository(
    private val api: ApiService,
    private val gson: Gson,
) {

    suspend fun searchUsers(keyword: String): List<UserDto> =
        call { api.searchUsers(keyword).requireData() }

    suspend fun userProfile(userId: String): UserDto =
        call { api.userProfile(userId).requireData() }

    suspend fun sendRequest(toUserId: String, message: String?) {
        val bytes = gson.toJson(SendFriendRequestBody(toUserId, message)).toByteArray(Charsets.UTF_8)
        call {
            api.sendFriendRequest(
                idempotencyKey = "friend-request-" + UUID.randomUUID(),
                contentDigest = contentDigest(bytes),
                body = bytes.asJsonBody(),
            ).requireSuccess()
        }
    }

    suspend fun requests(type: String): List<FriendRequestDto> =
        call { api.friendRequests(type).requireData() }

    suspend fun accept(requestId: String) {
        call {
            api.acceptFriendRequest("friend-accept-" + UUID.randomUUID(), requestId).requireSuccess()
        }
    }

    suspend fun reject(requestId: String) {
        call {
            api.rejectFriendRequest("friend-reject-" + UUID.randomUUID(), requestId).requireSuccess()
        }
    }

    suspend fun myQrCode(): FriendQrCodeDto =
        call { api.myFriendQrCode().requireData() }

    suspend fun resolveQr(token: String): FriendQrProfileDto =
        call { api.resolveFriendQr(token).requireData() }

    suspend fun resetQrCode() {
        call {
            api.resetFriendQrCode("friend-qr-reset-" + UUID.randomUUID()).requireSuccess()
        }
    }

    private fun ByteArray.asJsonBody(): RequestBody = toRequestBody(JSON_MEDIA_TYPE)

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
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private fun contentDigest(bytes: ByteArray): String {
            val hash = MessageDigest.getInstance("SHA-256").digest(bytes)
            return "sha-256=:" + Base64.getEncoder().encodeToString(hash) + ":"
        }
    }
}
