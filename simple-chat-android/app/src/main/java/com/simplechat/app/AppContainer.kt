package com.simplechat.app

import android.content.Context
import com.simplechat.app.data.ApiClient
import com.simplechat.app.data.AuthRepository
import com.simplechat.app.data.ChatRepository
import com.simplechat.app.data.ChatSocket
import com.simplechat.app.data.SessionStore

/**
 * 手写依赖容器，替代 Hilt。
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val sessionStore = SessionStore(appContext)

    private val apiClient = ApiClient(sessionStore)

    val authRepository = AuthRepository(apiClient.api, sessionStore)

    val chatRepository = ChatRepository(apiClient.api, apiClient.gson)

    val chatSocket = ChatSocket(
        gson = apiClient.gson,
        tokenProvider = { forceRefresh -> apiClient.ensureValidAccessToken(forceRefresh) },
        hasSession = { sessionStore.current != null },
        onAuthFailure = { sessionStore.clear() },
    )
}
