package com.simplechat.app.data

import com.google.gson.JsonParser
import com.simplechat.app.data.model.ApiException
import com.simplechat.app.data.model.LoginRequest
import com.simplechat.app.data.model.RefreshRequest
import com.simplechat.app.data.model.RegisterRequest
import com.simplechat.app.data.model.requireData
import com.simplechat.app.data.model.requireSuccess
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException

class AuthRepository(
    private val api: ApiService,
    private val sessionStore: SessionStore,
) {

    suspend fun login(username: String, password: String) {
        try {
            val deviceId = sessionStore.deviceId()
            val response = api.login(LoginRequest(username.trim(), password, "password", deviceId))
                .requireData()
            val accessToken = response.accessToken ?: throw ApiException("登录响应缺少令牌")
            val refreshToken = response.refreshToken ?: throw ApiException("登录响应缺少刷新令牌")
            val loginUser = response.user ?: throw ApiException("登录响应缺少用户信息")
            val userId = loginUser.id ?: throw ApiException("登录响应缺少用户信息")
            sessionStore.save(
                Session(
                    token = accessToken,
                    refreshToken = refreshToken,
                    deviceId = deviceId,
                    userId = userId,
                    username = username.trim(),
                    nickname = loginUser.displayName,
                    accessExpiresAt = System.currentTimeMillis() + (response.expiresIn ?: 0) * 1000L,
                )
            )
            try {
                val profile = api.me("Bearer $accessToken").requireData()
                val current = sessionStore.current
                if (current != null && current.userId == userId) {
                    sessionStore.save(
                        current.copy(
                            username = profile.username.orEmpty(),
                            nickname = profile.nickname,
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // 资料补全失败不影响登录；保留登录响应中的展示名
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            throw e.toApiException()
        }
    }

    suspend fun register(username: String, password: String, nickname: String) {
        try {
            api.register(RegisterRequest(username.trim(), password, nickname.trim()))
                .requireSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            throw e.toApiException()
        }
    }

    suspend fun logout() {
        val session = sessionStore.current
        try {
            if (session != null) {
                api.logout(RefreshRequest(session.refreshToken, session.deviceId))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 本地登录态必须清理，服务端失败不阻塞退出。
        } finally {
            sessionStore.clear()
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
}
