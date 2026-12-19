package com.simplechat.app

import android.content.Context
import coil.Coil
import coil.ImageLoader
import com.simplechat.app.data.ApiClient
import com.simplechat.app.data.AuthRepository
import com.simplechat.app.data.CallCoordinator
import com.simplechat.app.data.CallRepository
import com.simplechat.app.data.ChatRepository
import com.simplechat.app.data.ChatSocket
import com.simplechat.app.data.ConversationStore
import com.simplechat.app.data.ConversationTitleCache
import com.simplechat.app.data.FriendRepository
import com.simplechat.app.data.LocalMessageStore
import com.simplechat.app.data.MomentRepository
import com.simplechat.app.data.SessionStore
import com.simplechat.app.data.SyncManager
import com.simplechat.app.data.media.ImageCompressor
import com.simplechat.app.data.media.MediaRepository
import com.simplechat.app.data.media.VideoMetadataReader
import com.simplechat.app.data.media.VoicePlayer
import com.simplechat.app.data.media.VoiceRecorder
import com.simplechat.app.navigation.ChatTarget
import com.simplechat.app.notification.MessageNotifier
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * 手写依赖容器，替代 Hilt。
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val sessionStore = SessionStore(appContext)

    val conversationCache = ConversationTitleCache()

    val activeConversation = MutableStateFlow<String?>(null)

    val pendingChat = MutableStateFlow<ChatTarget?>(null)

    private val apiClient = ApiClient(sessionStore)

    val authRepository = AuthRepository(apiClient.api, sessionStore)

    val chatRepository = ChatRepository(apiClient.api, apiClient.gson)

    val friendRepository = FriendRepository(apiClient.api, apiClient.gson)

    val conversationStore = ConversationStore(
        context = appContext,
        gson = apiClient.gson,
        userIdProvider = { sessionStore.current?.userId },
    )

    val localMessageStore = LocalMessageStore()

    val syncManager = SyncManager(
        repository = chatRepository,
        store = localMessageStore,
    )

    val imageLoader: ImageLoader = ImageLoader.Builder(appContext)
        .okHttpClient(apiClient.okHttpClient)
        .crossfade(true)
        .build()

    val mediaRepository = MediaRepository(
        api = apiClient.api,
        imageCompressor = ImageCompressor(appContext, imageLoader),
    )

    val momentRepository = MomentRepository(apiClient.api, apiClient.gson)

    val callRepository = CallRepository(apiClient.api, apiClient.gson)

    val callCoordinator = CallCoordinator(apiClient.gson)

    val videoMetadataReader = VideoMetadataReader(appContext)

    val httpClient = apiClient.okHttpClient

    val voiceRecorder = VoiceRecorder(appContext)

    val voicePlayer = VoicePlayer(
        context = appContext,
        httpClient = apiClient.okHttpClient,
    )

    val chatSocket = ChatSocket(
        gson = apiClient.gson,
        tokenProvider = { forceRefresh -> apiClient.ensureValidAccessToken(forceRefresh) },
        hasSession = { sessionStore.current != null },
        onAuthFailure = { sessionStore.clear() },
    )

    val messageNotifier = MessageNotifier(
        context = appContext,
        conversationCache = conversationCache,
        activeConversation = activeConversation,
        myUserIdProvider = { sessionStore.current?.userId },
    )

    fun mediaUrl(fileId: String): String = apiClient.mediaUrl(fileId)

    init {
        Coil.setImageLoader(imageLoader)
    }
}
