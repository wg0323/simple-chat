package com.simplechat.app.data

import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * 401 时刷新 access token 并重放一次；登录、注册、刷新、登出自身不触发刷新。
 */
class AuthAuthenticator(
    private val sessionStore: SessionStore,
    private val tokenRefresher: TokenRefresher,
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.request.url.encodedPath in NO_REFRESH_PATHS) {
            return null
        }
        if (responseCount(response) > MAX_RETRIES) {
            return null
        }
        val failedToken = response.request.header(HEADER_AUTHORIZATION)?.removePrefix(BEARER_PREFIX)
        val current = sessionStore.current ?: return null
        if (failedToken != null && current.token != failedToken) {
            return retryWith(response.request, current.token)
        }
        if (!tokenRefresher.refreshBlocking(current.refreshToken)) {
            return null
        }
        val newToken = sessionStore.current?.token ?: return null
        return retryWith(response.request, newToken)
    }

    private fun retryWith(request: Request, token: String): Request {
        return request.newBuilder()
            .header(HEADER_AUTHORIZATION, BEARER_PREFIX + token)
            .build()
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }

    companion object {
        private const val HEADER_AUTHORIZATION = "Authorization"
        private const val BEARER_PREFIX = "Bearer "
        private const val MAX_RETRIES = 2
        private val NO_REFRESH_PATHS = setOf(
            "/api/auth/login",
            "/api/auth/register",
            "/api/auth/refresh",
            "/api/auth/logout",
        )
    }
}
