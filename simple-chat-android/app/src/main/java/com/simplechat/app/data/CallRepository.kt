package com.simplechat.app.data

import android.util.Base64
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.simplechat.app.data.model.ApiException
import com.simplechat.app.data.model.CallDto
import com.simplechat.app.data.model.CallTokenDto
import com.simplechat.app.BuildConfig
import com.simplechat.app.data.model.StartCallBody
import com.simplechat.app.data.model.requireData
import kotlinx.coroutines.CancellationException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.net.URI
import java.security.MessageDigest
import java.util.UUID

/**
 * 一对一视频通话接口仓库：写接口统一携带 Idempotency-Key，带 body 时附带 Content-Digest。
 */
class CallRepository(
    private val api: ApiService,
    private val gson: Gson,
) {

    suspend fun startCall(conversationId: String): CallDto = call {
        val bytes = gson.toJson(StartCallBody(conversationId)).toByteArray(Charsets.UTF_8)
        api.startCall(
            idempotencyKey = "call-start-" + UUID.randomUUID(),
            contentDigest = digest(bytes),
            body = bytes.asJsonBody(),
        ).requireData()
    }

    suspend fun accept(callId: String): CallDto = call {
        api.acceptCall("call-accept-" + UUID.randomUUID(), callId).requireData()
    }

    suspend fun reject(callId: String): CallDto = call {
        api.rejectCall("call-reject-" + UUID.randomUUID(), callId).requireData()
    }

    suspend fun cancel(callId: String): CallDto = call {
        api.cancelCall("call-cancel-" + UUID.randomUUID(), callId).requireData()
    }

    suspend fun end(callId: String): CallDto = call {
        api.endCall("call-end-" + UUID.randomUUID(), callId).requireData()
    }

    suspend fun getCall(callId: String): CallDto = call {
        api.call(callId).requireData()
    }

    suspend fun token(callId: String): CallTokenDto = call {
        val dto = api.callToken(callId).requireData()
        dto.copy(url = dto.url?.let { normalizeLiveKitUrl(it, BuildConfig.SERVER_HOST) })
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

    private fun ByteArray.asJsonBody(): RequestBody = toRequestBody(JSON_MEDIA_TYPE)

    private fun digest(bytes: ByteArray): String {
        val hash = MessageDigest.getInstance(SHA_256).digest(bytes)
        return "sha-256=:" + Base64.encodeToString(hash, Base64.NO_WRAP) + ":"
    }

    companion object {
        private const val SHA_256 = "SHA-256"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}

private const val LIVEKIT_LOOPBACK = "127.0.0.1"
private const val LIVEKIT_LOCALHOST = "localhost"

/**
 * 开发阶段后端未显式配置 LIVEKIT_URL 时会下发 ws://127.0.0.1:7880；
 * 手机/模拟器无法访问自身回环地址，这里统一替换为 gradle.properties 的 serverHost。
 */
internal fun normalizeLiveKitUrl(rawUrl: String, serverHost: String): String {
    val host = try {
        URI(rawUrl).host
    } catch (_: Exception) {
        null
    } ?: return rawUrl
    if (host != LIVEKIT_LOOPBACK && host != LIVEKIT_LOCALHOST) {
        return rawUrl
    }
    return rawUrl.replaceFirst(host, serverHost)
}
