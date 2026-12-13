package com.simplechat.app.data

import com.google.gson.JsonParser
import com.simplechat.app.data.model.RefreshRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException

/**
 * refresh token 单飞刷新：成功写回新 token 对。
 * 只有服务端明确判定凭证失效时才清空登录态；网络错误、5xx、限流保留本地会话。
 */
class TokenRefresher(
    private val sessionStore: SessionStore,
    private val refreshApi: RefreshApi,
) {

    private val mutex = Mutex()

    suspend fun refresh(expectedRefreshToken: String? = null): Session? = mutex.withLock {
        val session = sessionStore.current ?: return@withLock null
        if (expectedRefreshToken != null && session.refreshToken != expectedRefreshToken) {
            return@withLock session
        }
        val response = try {
            refreshApi.refresh(RefreshRequest(session.refreshToken, session.deviceId))
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            if (isCredentialInvalid(e.errorCode())) {
                sessionStore.clear()
            }
            return@withLock null
        } catch (_: Exception) {
            return@withLock null
        }
        if (response.code != 0) {
            if (isCredentialInvalid(response.code)) {
                sessionStore.clear()
            }
            return@withLock null
        }
        val data = response.data
        if (data?.accessToken == null || data.refreshToken == null) {
            return@withLock null
        }
        val newSession = session.copy(
            token = data.accessToken,
            refreshToken = data.refreshToken,
            accessExpiresAt = System.currentTimeMillis() + (data.expiresIn ?: 0) * 1000L,
        )
        sessionStore.save(newSession)
        newSession
    }

    fun refreshBlocking(expectedRefreshToken: String? = null): Boolean =
        runBlocking { refresh(expectedRefreshToken) != null }

    private fun HttpException.errorCode(): Int? {
        return try {
            val body = response()?.errorBody()?.string() ?: return null
            JsonParser.parseString(body).asJsonObject.get("code")?.asInt
        } catch (_: Exception) {
            null
        }
    }

    private fun isCredentialInvalid(code: Int?): Boolean {
        return code == ACCOUNT_DISABLED || code == REFRESH_INVALID || code == SESSION_REVOKED
    }

    companion object {
        private const val ACCOUNT_DISABLED = 40105
        private const val REFRESH_INVALID = 40107
        private const val SESSION_REVOKED = 40110
    }
}
