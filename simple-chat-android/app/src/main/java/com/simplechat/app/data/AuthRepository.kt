package com.simplechat.app.data

import com.simplechat.app.data.model.ApiException
import com.simplechat.app.data.model.LoginRequest
import com.simplechat.app.data.model.RegisterRequest
import com.simplechat.app.data.model.requireData
import kotlinx.coroutines.CancellationException

class AuthRepository(
    private val api: ApiService,
    private val sessionStore: SessionStore,
) {

    suspend fun login(username: String, password: String) {
        try {
            val response = api.login(LoginRequest(username.trim(), password)).requireData()
            val token = response.accessToken ?: throw ApiException("登录响应缺少令牌")
            val user = response.user ?: throw ApiException("登录响应缺少用户信息")
            sessionStore.save(
                Session(
                    token = token,
                    userId = user.id.orEmpty(),
                    username = user.username.orEmpty(),
                    nickname = user.nickname,
                )
            )
        } catch (e: CancellationException) {
            throw e
        }
    }

    suspend fun register(username: String, password: String, nickname: String) {
        try {
            val response = api.register(RegisterRequest(username.trim(), password, nickname.trim()))
                .requireData()
            val token = response.accessToken ?: throw ApiException("注册响应缺少令牌")
            val user = response.user ?: throw ApiException("注册响应缺少用户信息")
            sessionStore.save(
                Session(
                    token = token,
                    userId = user.id.orEmpty(),
                    username = user.username.orEmpty(),
                    nickname = user.nickname,
                )
            )
        } catch (e: CancellationException) {
            throw e
        }
    }

    suspend fun logout() {
        try {
            api.logout()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 本地登录态必须清理，服务端失败不阻塞退出。
        } finally {
            sessionStore.clear()
        }
    }
}
