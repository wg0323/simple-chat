package com.simplechat.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.simplechat.app.data.CallCoordinator
import com.simplechat.app.data.ChatSocket
import com.simplechat.app.data.ConversationStore
import com.simplechat.app.data.ConversationTitleCache
import com.simplechat.app.data.LocalMessageStore
import com.simplechat.app.data.Session
import com.simplechat.app.data.SessionStore
import com.simplechat.app.data.SocketEvent
import com.simplechat.app.data.SyncManager
import com.simplechat.app.notification.MessageNotifier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class LoggedIn(val session: Session) : SessionState
}

class AppViewModel(
    private val sessionStore: SessionStore,
    private val socket: ChatSocket,
    private val messageNotifier: MessageNotifier,
    private val conversationCache: ConversationTitleCache,
    private val conversationStore: ConversationStore,
    private val messageStore: LocalMessageStore,
    private val syncManager: SyncManager,
    private val callCoordinator: CallCoordinator,
) : ViewModel() {

    val sessionState: StateFlow<SessionState> = sessionStore.session
        .map { session -> if (session == null) SessionState.LoggedOut else SessionState.LoggedIn(session) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionState.Loading)

    private var connectedUserId: String? = null
    private var syncJob: Job? = null

    init {
        viewModelScope.launch {
            sessionStore.session.collect { session ->
                sessionStore.updateCurrent(session)
                if (session == null) {
                    connectedUserId = null
                    syncJob?.cancel()
                    socket.disconnect()
                    messageNotifier.cancelAll()
                    conversationCache.clear()
                    conversationStore.clear()
                    messageStore.clear()
                    callCoordinator.reset()
                } else if (session.userId != connectedUserId) {
                    connectedUserId = session.userId
                    syncJob?.cancel()
                    messageStore.clear()
                    conversationStore.load()
                    socket.connect()
                }
            }
        }
        viewModelScope.launch {
            socket.events.collect { event ->
                when (event) {
                    is SocketEvent.MessageNew -> {
                        messageNotifier.notifyMessage(event)
                        messageStore.merge(event.conversationId, listOf(event.message))
                    }
                    is SocketEvent.Ready -> triggerSync()
                    is SocketEvent.CallEvent -> callCoordinator.onSocketEvent(event)
                    else -> Unit
                }
            }
        }
    }

    private fun triggerSync() {
        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            try {
                syncManager.sync()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // 补拉失败不打断连接，下次 ready 或进入会话页再补。
            }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AppViewModel(
                    sessionStore = container.sessionStore,
                    socket = container.chatSocket,
                    messageNotifier = container.messageNotifier,
                    conversationCache = container.conversationCache,
                    conversationStore = container.conversationStore,
                    messageStore = container.localMessageStore,
                    syncManager = container.syncManager,
                    callCoordinator = container.callCoordinator,
                )
            }
        }
    }
}
