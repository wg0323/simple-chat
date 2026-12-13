package com.simplechat.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.simplechat.app.data.ChatSocket
import com.simplechat.app.data.ConversationTitleCache
import com.simplechat.app.data.Session
import com.simplechat.app.data.SessionStore
import com.simplechat.app.data.SocketEvent
import com.simplechat.app.notification.MessageNotifier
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
) : ViewModel() {

    val sessionState: StateFlow<SessionState> = sessionStore.session
        .map { session -> if (session == null) SessionState.LoggedOut else SessionState.LoggedIn(session) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionState.Loading)

    private var connectedUserId: String? = null

    init {
        viewModelScope.launch {
            sessionStore.session.collect { session ->
                sessionStore.updateCurrent(session)
                if (session == null) {
                    connectedUserId = null
                    socket.disconnect()
                    messageNotifier.cancelAll()
                    conversationCache.clear()
                } else if (session.userId != connectedUserId) {
                    connectedUserId = session.userId
                    socket.connect()
                }
            }
        }
        viewModelScope.launch {
            socket.events.collect { event ->
                if (event is SocketEvent.MessageNew) {
                    messageNotifier.notifyMessage(event)
                }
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
                )
            }
        }
    }
}
